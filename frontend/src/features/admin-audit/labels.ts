import { ASSEMBLY_STATUSES, ORDER_STATUSES } from "@/lib/orders";
import { PROVINCES } from "@/lib/provinces";

export const ACTIONS: Record<string, string> = {
  STAFF_LOGIN: "Nhân viên đăng nhập",
  ACCOUNT_CREATED: "Tạo tài khoản",
  ACCOUNT_UPDATED: "Sửa tài khoản",
  ACCOUNT_LOCKED: "Khóa tài khoản",
  ACCOUNT_UNLOCKED: "Mở khóa tài khoản",
  PERMISSIONS_CHANGED: "Đổi quyền cấp thêm",
  PRICE_CHANGED: "Đổi giá",
  STOCK_APPROVED: "Duyệt phiếu kho",
  SHIPPING_CHANGED: "Đổi phí giao hàng",
  ORDER_STATUS_CHANGED: "Đổi trạng thái đơn",
  PAYMENT_CONFIRMED: "Xác nhận đã nhận tiền",
  REFUND_APPROVED: "Duyệt hoàn tiền",
  ASSEMBLY_CHANGED: "Cập nhật phiếu lắp ráp",
  PART_REPLACED: "Thay linh kiện lỗi",
  SETTINGS_CHANGED: "Đổi cấu hình cửa hàng",
};

export const FIELDS: Record<string, string> = {
  ...PROVINCES,
  fullName: "Họ tên",
  phone: "Số điện thoại",
  role: "Vai trò",
  extraPermissions: "Quyền cấp thêm",
  locked: "Bị khóa",
  type: "Loại phiếu",
  reason: "Lý do",
  status: "Trạng thái",
  amount: "Số tiền",
  name: "Tên cửa hàng",
  hotline: "Hotline",
  email: "Email",
  address: "Địa chỉ",
  bankName: "Ngân hàng",
  bankAccount: "Số tài khoản",
  bankOwner: "Chủ tài khoản",
  transferHours: "Số giờ chờ chuyển khoản",
  assemblyFee: "Phí lắp ráp",
  technician: "Kỹ thuật viên",
  result: "Kết quả",
  variantId: "Mã biến thể",
  faultySerial: "Serial món lỗi",
  newSerial: "Serial món thay",
  version: "Lần sửa",
  note: "Ghi chú",
  listPrice: "Giá niêm yết",
  salePrice: "Giá khuyến mãi",
  saleFrom: "Khuyến mãi từ",
  saleUntil: "Khuyến mãi đến",
};

const VALUES: Record<string, string> = {
  ...ASSEMBLY_STATUSES,
  ...ORDER_STATUSES,
  true: "có",
  false: "không",
  RECEIPT: "Phiếu nhập",
  ISSUE: "Phiếu xuất",
  STOCKTAKE: "Phiếu kiểm kê",
};

export const showValue = (value: string | undefined | null) =>
  value ? (VALUES[value] ?? value) : "trống";
