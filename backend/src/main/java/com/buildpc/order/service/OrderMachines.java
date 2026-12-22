package com.buildpc.order.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.buildpc.assembly.dto.Machine;
import com.buildpc.assembly.dto.MachinePart;
import com.buildpc.cart.service.CartService;
import com.buildpc.inventory.service.BundleService;
import com.buildpc.order.dto.OrderLine;
import com.buildpc.order.dto.OrderLineRequest;
import com.buildpc.product.dto.VariantInfo;
import com.buildpc.product.service.VariantCatalog;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class OrderMachines {

    private final CartService carts;
    private final BundleService bundles;
    private final VariantCatalog catalog;

    List<Map<Long, Integer>> chosen(long userId, List<Long> assemblyIds, List<OrderLineRequest> lines) {
        var found = carts.assemblies(userId, assemblyIds);
        var needed = new HashMap<Long, Integer>();
        found.forEach(parts -> parts.forEach((id, quantity) -> needed.merge(id, quantity, Integer::sum)));
        lines.forEach(line -> needed.merge(line.variantId(), -line.quantity(), Integer::sum));
        if (found.size() < Set.copyOf(assemblyIds).size() || needed.values().stream().anyMatch(left -> left > 0)) {
            throw OrderException.conflict("ASSEMBLY_CHANGED",
                    "Bộ máy cần lắp trong giỏ vừa thay đổi. Vui lòng xem lại giỏ hàng");
        }
        return found;
    }

    List<Machine> of(List<OrderLine> lines, List<Map<Long, Integer>> assemblies) {
        var kits = bundles.of(lines.stream().map(OrderLine::variantId).toList());
        var names = catalog.describe(Stream.concat(kits.values().stream(), assemblies.stream())
                .flatMap(parts -> parts.keySet().stream()).collect(Collectors.toSet()));
        return Stream.concat(
                assemblies.stream().map(parts -> new Machine("Máy lắp theo yêu cầu", 1, toParts(parts, names))),
                lines.stream().filter(line -> kits.containsKey(line.variantId())).map(line -> new Machine(line.name(),
                        line.quantity(), toParts(kits.get(line.variantId()), names)))).toList();
    }

    private static List<MachinePart> toParts(Map<Long, Integer> parts, Map<Long, VariantInfo> names) {
        return parts.entrySet().stream().sorted(Map.Entry.comparingByKey()).map(part -> new MachinePart(
                names.get(part.getKey()).sku(), names.get(part.getKey()).name(), part.getValue())).toList();
    }
}
