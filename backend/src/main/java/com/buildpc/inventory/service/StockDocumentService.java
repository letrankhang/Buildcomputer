package com.buildpc.inventory.service;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;

import com.buildpc.audit.service.ActorDirectory;
import com.buildpc.audit.service.AuditService;
import com.buildpc.audit.service.AuditTarget;
import com.buildpc.common.pages.PageRefresh;
import com.buildpc.common.security.Actor;
import com.buildpc.common.web.PageResponse;
import com.buildpc.inventory.dto.DocumentLineRequest;
import com.buildpc.inventory.dto.DocumentLineResponse;
import com.buildpc.inventory.dto.DocumentRequest;
import com.buildpc.inventory.dto.DocumentResponse;
import com.buildpc.inventory.dto.DocumentStatus;
import com.buildpc.inventory.dto.DocumentSummary;
import com.buildpc.inventory.dto.DocumentType;
import com.buildpc.inventory.dto.FaultyPart;
import com.buildpc.inventory.dto.GoodsLine;
import com.buildpc.inventory.dto.MovementResponse;
import com.buildpc.inventory.dto.ReturnedGoods;
import com.buildpc.inventory.dto.TransferRequest;
import com.buildpc.inventory.dto.TransferRequest.TransferLine;
import com.buildpc.inventory.dto.WarehouseQuantity;
import com.buildpc.inventory.entity.ReservationId;
import com.buildpc.inventory.entity.SerialItem;
import com.buildpc.inventory.entity.StockDocument;
import com.buildpc.inventory.entity.StockDocumentLine;
import com.buildpc.inventory.entity.StockMovement;
import com.buildpc.inventory.entity.StockReservation;
import com.buildpc.inventory.repository.SerialItemRepository;
import com.buildpc.inventory.repository.StockDocumentRepository;
import com.buildpc.inventory.repository.StockMovementRepository;
import com.buildpc.inventory.repository.StockRepository;
import com.buildpc.inventory.repository.SupplierRepository;
import com.buildpc.product.dto.VariantInfo;
import com.buildpc.product.service.VariantCatalog;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class StockDocumentService {

    private record Approval(DocumentType type, String reason) {
    }

    private final StockDocumentRepository documents;
    private final StockMovementRepository movements;
    private final SerialItemRepository serials;
    private final StockRepository stocks;
    private final SupplierRepository suppliers;
    private final StockService stockService;
    private final WarehouseService warehouses;
    private final VariantCatalog catalog;
    private final ActorDirectory actors;
    private final AuditService audit;
    private final PageRefresh pages;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PageResponse<DocumentSummary> search(DocumentType type, DocumentStatus status, int page, int size) {
        var found = documents.search(type, status, PageRequest.of(page, size, Sort.by("id").descending()));
        var names = warehouses.names();
        return new PageResponse<>(found.map(document -> new DocumentSummary(document.getId(), document.code(),
                document.getType(), document.getStatus(), names.get(document.getWarehouseId()),
                names.get(document.getToWarehouseId()), document.getReason(), document.getCreatedBy(),
                document.getCreatedAt())).getContent(), page, size, found.getTotalElements());
    }

    @Transactional(readOnly = true)
    public PageResponse<MovementResponse> movements(Long variantId, int page, int size) {
        var found = movements.search(variantId, PageRequest.of(page, size, Sort.by("id").descending()));
        var variants = catalog.describe(found.map(StockMovement::getVariantId).toSet());
        var names = warehouses.names();
        return new PageResponse<>(found.map(movement -> new MovementResponse(movement.getId(),
                variants.get(movement.getVariantId()).sku(), names.get(movement.getWarehouseId()), movement.getDocument().getId(),
                movement.getDocument().code(), movement.getQuantity(), movement.getBeforeQty(),
                movement.getAfterQty(), movement.getCreatedBy(), movement.getCreatedAt())).getContent(),
                page, size, found.getTotalElements());
    }

    @Transactional(readOnly = true)
    public DocumentResponse get(long id) {
        return toResponse(documents.findById(id).orElseThrow(StockDocumentService::missing));
    }

    @Transactional
    public DocumentResponse create(long userId, DocumentRequest request) {
        return save(draft(actors.email(userId), request.type(), warehouses.mainId()), request);
    }

    @Transactional
    public DocumentResponse update(long id, DocumentRequest request) {
        var document = lockDraft(id, request.version());
        if (request.type() != document.getType()) {
            throw InventoryException.invalid("DOCUMENT_TYPE", "Không đổi được loại phiếu");
        }
        return save(document, request);
    }

    @Transactional
    public DocumentResponse createTransfer(long userId, TransferRequest request) {
        return save(draft(actors.email(userId), DocumentType.TRANSFER, request.fromWarehouseId()), request);
    }

    @Transactional
    public DocumentResponse updateTransfer(long id, TransferRequest request) {
        var document = lockDraft(id, request.version());
        if (document.getType() != DocumentType.TRANSFER) {
            throw missing();
        }
        return save(document, request);
    }

    @Transactional
    public DocumentResponse cancel(long id, int version) {
        var document = lockDraft(id, version);
        document.cancel();
        documents.flush();
        return toResponse(document);
    }

    @Transactional
    public DocumentResponse approve(Actor actor, long id, int version) {
        var document = lockDraft(id, version);
        apply(document, actors.email(actor.userId()));
        audit.record(actor, "STOCK_APPROVED", new AuditTarget("STOCK_DOCUMENT", id, document.code()), null,
                new Approval(document.getType(), document.getReason()));
        return toResponse(document);
    }

    // Why: the goods an order holds leave in the same step, so nobody else can take them in between.
    @Transactional(propagation = Propagation.MANDATORY)
    public long issueReserved(String by, String reference, Map<Long, List<String>> serials) {
        var places = stockService.lockHeld(reference).stream().map(held -> held.getId().warehouseId()).distinct()
                .toList();
        if (places.size() > 1) {
            throw InventoryException.conflict("WAREHOUSE_NOT_CHOSEN",
                    "Đơn đang giữ hàng ở " + places.size() + " kho. Hãy chọn kho xuất trước");
        }
        var held = stockService.release(reference);
        if (held.isEmpty() || !held.keySet().containsAll(serials.keySet())) {
            throw InventoryException.invalid("LINE_UNKNOWN", "Danh sách serial không khớp sản phẩm trong đơn");
        }
        var lines = held.entrySet().stream().map(line -> toLine(DocumentType.ISSUE, new DocumentLineRequest(
                line.getKey(), line.getValue(), null, serials.getOrDefault(line.getKey(), List.of())), Map.of()))
                .toList();
        return book(by, DocumentType.ISSUE, places.getFirst(), "Giao đơn " + reference, lines);
    }

    // Why: goods missing in the chosen warehouse are brought from where the order already holds them.
    @Transactional(propagation = Propagation.MANDATORY)
    public void shipFrom(String by, String reference, long warehouseId) {
        warehouses.name(warehouseId);
        var held = stockService.lockHeld(reference);
        if (held.isEmpty()) {
            throw InventoryException.conflict("GOODS_LEFT", "Hàng của đơn này đã xuất kho");
        }
        var free = new TreeMap<>(stockService.available(warehouseId,
                held.stream().map(line -> line.getId().variantId()).toList()));
        var missing = new TreeMap<Long, List<StockDocumentLine>>();
        var moved = held.stream().filter(line -> line.getId().warehouseId() != warehouseId).toList();
        for (var line : moved) {
            stockService.letGo(line);
            var variantId = line.getId().variantId();
            var here = Math.min(free.get(variantId), line.getQuantity());
            free.merge(variantId, -here, Integer::sum);
            if (here < line.getQuantity()) {
                missing.computeIfAbsent(line.getId().warehouseId(), from -> new ArrayList<>()).add(
                        new StockDocumentLine(variantId, line.getQuantity() - here, null, null, List.of()));
            }
        }
        missing.forEach((from, lines) -> {
            var transfer = draft(by, DocumentType.TRANSFER, from);
            transfer.setToWarehouseId(warehouseId);
            book(transfer, "Chuyển hàng cho đơn " + reference, lines);
        });
        for (StockReservation line : moved) {
            stockService.hold(new ReservationId(reference, warehouseId, line.getId().variantId()), line.getQuantity());
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public long takeBack(String by, String reference, long issueId) {
        var current = serialsOf(issueId);
        var issue = documents.findById(issueId).orElseThrow();
        var lines = issue.getLines().stream()
                .map(line -> new StockDocumentLine(line.getVariantId(), line.getQuantity(), null, null,
                        current.getOrDefault(line.getVariantId(), List.of()))).toList();
        serials.deleteByDocumentId(issueId);
        return book(by, DocumentType.RETURN, issue.getWarehouseId(), "Hàng hoàn về của đơn " + reference, lines);
    }

    @Transactional(readOnly = true)
    public List<GoodsLine> goods(String reference, Long issueId) {
        var places = issueId == null ? stockService.held(reference) : issuedFrom(issueId);
        var known = issueId == null ? Map.<Long, List<String>>of() : serialsOf(issueId);
        return catalog.describe(places.keySet()).values().stream().sorted(Comparator.comparing(VariantInfo::sku))
                .map(variant -> new GoodsLine(variant.id(), variant.sku(), variant.name(), variant.warrantyMonths(),
                        places.get(variant.id()).stream().mapToInt(WarehouseQuantity::quantity).sum(),
                        known.getOrDefault(variant.id(), List.of()), places.get(variant.id()))).toList();
    }

    private Map<Long, List<WarehouseQuantity>> issuedFrom(long issueId) {
        var issue = documents.findById(issueId).orElseThrow();
        var name = warehouses.name(issue.getWarehouseId());
        return issue.getLines().stream().collect(Collectors.toMap(StockDocumentLine::getVariantId,
                line -> List.of(new WarehouseQuantity(issue.getWarehouseId(), name, line.getQuantity()))));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void replaceFaulty(String by, String reference, long issueId, FaultyPart part) {
        if (documents.findById(issueId).orElseThrow().getLines().stream()
                .noneMatch(line -> line.getVariantId() == part.variantId())) {
            throw InventoryException.invalid("LINE_UNKNOWN", "Linh kiện này không có trong đơn");
        }
        exchange(by, reference, issueId, new ReturnedGoods(part.variantId(), 1, part.faultySerial(), false),
                part.newSerial());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void exchange(String by, String reference, long issueId, ReturnedGoods goods, String newSerial) {
        if ((goods.serial() == null) != (newSerial == null)) {
            throw unknownSerial();
        }
        returnGoods(by, reference, issueId, goods);
        var fresh = new ReturnedGoods(goods.variantId(), goods.quantity(), newSerial, false);
        var warehouse = stockService.warehouseFor(Map.of(goods.variantId(), goods.quantity()), warehouseOf(issueId));
        var replacement = book(by, DocumentType.ISSUE, warehouse, "Đổi hàng của đơn " + reference, List.of(line(fresh)));
        serials.findByDocumentId(replacement).forEach(serial -> serial.moveTo(issueId));
    }

    // Why: faulty goods leave the stock again at once, or the shop would sell them to the next customer.
    @Transactional(propagation = Propagation.MANDATORY)
    public void returnGoods(String by, String reference, long issueId, ReturnedGoods goods) {
        if (goods.serial() != null) {
            var known = serials.findByVariantIdAndSerialIn(goods.variantId(), List.of(goods.serial())).stream()
                    .filter(serial -> serial.getDocumentId() == issueId).findFirst()
                    .orElseThrow(StockDocumentService::unknownSerial);
            serials.delete(known);
            serials.flush();
        }
        book(by, DocumentType.RETURN, warehouseOf(issueId), "Hàng trả về của đơn " + reference, List.of(line(goods)));
        if (!goods.resellable()) {
            book(by, DocumentType.ISSUE, warehouseOf(issueId), "Loại hàng lỗi của đơn " + reference, List.of(line(goods)));
        }
    }

    private long warehouseOf(long documentId) {
        return documents.findById(documentId).orElseThrow().getWarehouseId();
    }

    private static StockDocumentLine line(ReturnedGoods goods) {
        return new StockDocumentLine(goods.variantId(), goods.quantity(), null, null,
                goods.serial() == null ? List.of() : List.of(goods.serial()));
    }

    private static InventoryException unknownSerial() {
        return InventoryException.invalid("SERIAL_UNKNOWN",
                "Nhập serial của món lỗi trong đơn này và serial của món thay");
    }

    private Map<Long, List<String>> serialsOf(long issueId) {
        return serials.findByDocumentId(issueId).stream().collect(Collectors.groupingBy(SerialItem::getVariantId,
                Collectors.mapping(SerialItem::getSerial, Collectors.toList())));
    }

    private StockDocument draft(String by, DocumentType type, long warehouseId) {
        var document = new StockDocument();
        document.setType(type);
        document.setWarehouseId(warehouseId);
        document.setCreatedBy(by);
        document.setCreatedAt(clock.instant());
        return document;
    }

    private long book(String by, DocumentType type, long warehouseId, String reason, List<StockDocumentLine> lines) {
        return book(draft(by, type, warehouseId), reason, lines);
    }

    private long book(StockDocument document, String reason, List<StockDocumentLine> lines) {
        document.setReason(reason);
        document.replaceLines(lines);
        documents.saveAndFlush(document);
        apply(document, document.getCreatedBy());
        return document.getId();
    }

    private void apply(StockDocument document, String approver) {
        var lines = document.getLines().stream()
                .sorted(Comparator.comparing(StockDocumentLine::getVariantId)).toList();
        var ids = lines.stream().map(StockDocumentLine::getVariantId).toList();
        var variants = catalog.describe(ids);
        ids.forEach(id -> {
            stocks.addMissing(document.getWarehouseId(), id);
            if (document.getToWarehouseId() != null) {
                stocks.addMissing(document.getToWarehouseId(), id);
            }
        });
        stocks.lockRows(ids);
        for (var line : lines) {
            if (document.getType() == DocumentType.ISSUE) {
                registerSerials(document, line, variants.get(line.getVariantId()));
            }
            change(document, document.getWarehouseId(), line, line.change(document.getType()), approver);
            if (document.getToWarehouseId() != null) {
                change(document, document.getToWarehouseId(), line, line.getQuantity(), approver);
            }
        }
        document.approve(approver, clock.instant());
        documents.flush();
        pages.afterCommit();
    }

    private void change(StockDocument document, long warehouseId, StockDocumentLine line, int change, String by) {
        if (change != 0) {
            var after = stocks.change(warehouseId, line.getVariantId(), change)
                    .orElseThrow(() -> stockService.notEnough(line.getVariantId(), warehouseId));
            movements.save(new StockMovement(document, warehouseId, line.getVariantId(), change, after, by,
                    clock.instant()));
        }
    }

    private void registerSerials(StockDocument document, StockDocumentLine line, VariantInfo variant) {
        var needed = variant.warrantyMonths() > 0 ? line.getQuantity() : line.getSerials().size();
        if (line.getSerials().size() != needed) {
            throw InventoryException.conflict("SERIAL_MISSING", variant.sku() + " có bảo hành nên cần đủ "
                    + needed + " serial, hiện có " + line.getSerials().size());
        }
        var used = serials.findByVariantIdAndSerialIn(variant.id(), line.getSerials());
        if (!used.isEmpty()) {
            throw serialUsed(variant.sku() + ": serial " + used.getFirst().getSerial() + " đã xuất kho trước đó");
        }
        try {
            serials.saveAllAndFlush(line.getSerials().stream()
                    .map(serial -> new SerialItem(variant.id(), serial, document.getId())).toList());
        } catch (DataIntegrityViolationException e) {
            throw serialUsed(variant.sku() + ": có serial vừa được xuất kho ở phiếu khác");
        }
    }

    private DocumentResponse save(StockDocument document, DocumentRequest request) {
        var type = request.type();
        if (type == DocumentType.RETURN || type == DocumentType.TRANSFER) {
            throw InventoryException.invalid("DOCUMENT_TYPE", type == DocumentType.RETURN
                    ? "Phiếu hàng hoàn được lập từ đơn hàng" : "Phiếu chuyển kho được lập ở màn chuyển kho");
        }
        var ids = request.lines().stream().map(DocumentLineRequest::variantId).toList();
        requireGoods(ids);
        if (request.warehouseId() != null) {
            warehouses.name(request.warehouseId());
            document.setWarehouseId(request.warehouseId());
        }
        if ((type == DocumentType.RECEIPT) != (request.supplierId() != null)) {
            throw InventoryException.invalid("SUPPLIER_REQUIRED", "Phiếu nhập cần nhà cung cấp, phiếu khác thì không");
        }
        if (request.supplierId() != null && !suppliers.existsById(request.supplierId())) {
            throw InventoryException.notFound("nhà cung cấp này");
        }
        var counted = type == DocumentType.STOCKTAKE ? stockService.onHand(document.getWarehouseId(), ids) : Map.<Long, Integer>of();
        var lines = request.lines().stream().map(line -> toLine(type, line, counted)).toList();
        var needsReason = type == DocumentType.ISSUE
                || type == DocumentType.STOCKTAKE && lines.stream().anyMatch(line -> line.change(type) != 0);
        if (needsReason && request.reason().isBlank()) {
            throw InventoryException.invalid("REASON_REQUIRED", type == DocumentType.ISSUE ? "Hãy nhập lý do xuất kho"
                    : "Số đếm khác số tồn. Hãy nhập lý do chênh lệch");
        }
        document.setSupplierId(request.supplierId());
        document.setReason(request.reason().strip());
        document.replaceLines(lines);
        return toResponse(documents.saveAndFlush(document));
    }

    private DocumentResponse save(StockDocument document, TransferRequest request) {
        requireGoods(request.lines().stream().map(TransferLine::variantId).toList());
        warehouses.name(request.fromWarehouseId());
        warehouses.name(request.toWarehouseId());
        if (request.fromWarehouseId().equals(request.toWarehouseId())) {
            throw InventoryException.invalid("SAME_WAREHOUSE", "Kho nhận phải khác kho chuyển");
        }
        document.setWarehouseId(request.fromWarehouseId());
        document.setToWarehouseId(request.toWarehouseId());
        document.setReason(request.reason().strip());
        document.replaceLines(request.lines().stream().map(line -> new StockDocumentLine(line.variantId(),
                line.quantity(), null, null, List.of())).toList());
        return toResponse(documents.saveAndFlush(document));
    }

    private void requireGoods(Collection<Long> ids) {
        if (new HashSet<>(ids).size() != ids.size()) {
            throw InventoryException.invalid("DUPLICATE_LINE", "Mỗi biến thể chỉ có một dòng trong phiếu");
        }
        if (catalog.describe(ids).size() != ids.size()) {
            throw InventoryException.notFound("một biến thể trong phiếu");
        }
        if (stockService.hasBundle(ids)) {
            throw InventoryException.invalid("BUNDLE_LINE",
                    "PC bộ ghép từ linh kiện không có tồn riêng. Hãy nhập hoặc xuất từng linh kiện");
        }
    }

    private static StockDocumentLine toLine(DocumentType type, DocumentLineRequest line, Map<Long, Integer> counted) {
        if (type != DocumentType.STOCKTAKE && line.quantity() == 0) {
            throw InventoryException.invalid("QUANTITY_REQUIRED", "Số lượng phải lớn hơn 0");
        }
        if ((type == DocumentType.RECEIPT) != (line.unitCost() != null)) {
            throw InventoryException.invalid("COST_REQUIRED", "Phiếu nhập cần giá nhập ở mỗi dòng, phiếu khác thì không");
        }
        var serials = line.serials().stream().map(serial -> serial.toUpperCase(Locale.ROOT)).distinct().toList();
        if (serials.size() != line.serials().size()) {
            throw InventoryException.invalid("SERIAL_REPEATED", "Có serial bị nhập hai lần");
        }
        if (type != DocumentType.ISSUE && !serials.isEmpty() || serials.size() > line.quantity()) {
            throw InventoryException.invalid("SERIAL_TOO_MANY", "Serial chỉ nhập ở phiếu xuất và không nhiều hơn số lượng");
        }
        return new StockDocumentLine(line.variantId(), line.quantity(), counted.get(line.variantId()),
                line.unitCost(), serials);
    }

    private StockDocument lockDraft(long id, Integer version) {
        var document = documents.lockById(id).orElseThrow(StockDocumentService::missing);
        if (document.getStatus() != DocumentStatus.DRAFT) {
            throw InventoryException.conflict("DOCUMENT_CLOSED",
                    "Phiếu đã duyệt hoặc đã hủy thì không đổi được. Nếu sai, hãy lập phiếu điều chỉnh");
        }
        if (!Objects.equals(version, document.getVersion())) {
            throw new ObjectOptimisticLockingFailureException(StockDocument.class, id);
        }
        return document;
    }

    private DocumentResponse toResponse(StockDocument document) {
        var variants = catalog.describe(document.getLines().stream().map(StockDocumentLine::getVariantId).toList());
        var supplier = document.getSupplierId() == null ? null
                : suppliers.findById(document.getSupplierId()).orElseThrow().getName();
        var lines = document.getLines().stream().map(line -> {
            var variant = variants.get(line.getVariantId());
            return new DocumentLineResponse(variant.id(), variant.sku(), variant.name(), variant.warrantyMonths(),
                    line.getQuantity(), line.getExpected(), line.getUnitCost(), line.getSerials());
        }).toList();
        var names = warehouses.names();
        return new DocumentResponse(document.getId(), document.code(), document.getType(), document.getStatus(),
                document.getSupplierId(), supplier, document.getWarehouseId(),
                names.get(document.getWarehouseId()), document.getToWarehouseId(),
                names.get(document.getToWarehouseId()), document.getReason(), document.getCreatedBy(),
                document.getCreatedAt(), document.getApprovedBy(), document.getApprovedAt(), document.getVersion(),
                lines);
    }

    private static InventoryException serialUsed(String detail) {
        return InventoryException.conflict("SERIAL_USED", detail);
    }

    private static InventoryException missing() {
        return InventoryException.notFound("phiếu kho này");
    }
}
