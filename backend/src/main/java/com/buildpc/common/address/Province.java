package com.buildpc.common.address;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

// Why: these are the 34 provinces and cities in force since 1 July 2025.
@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum Province {
    AN_GIANG("An Giang"),
    BAC_NINH("Bắc Ninh"),
    CAN_THO("Cần Thơ"),
    CAO_BANG("Cao Bằng"),
    CA_MAU("Cà Mau"),
    DAK_LAK("Đắk Lắk"),
    DA_NANG("Đà Nẵng"),
    DIEN_BIEN("Điện Biên"),
    DONG_NAI("Đồng Nai"),
    DONG_THAP("Đồng Tháp"),
    GIA_LAI("Gia Lai"),
    HAI_PHONG("Hải Phòng"),
    HA_NOI("Hà Nội"),
    HA_TINH("Hà Tĩnh"),
    HO_CHI_MINH("TP. Hồ Chí Minh"),
    HUE("Huế"),
    HUNG_YEN("Hưng Yên"),
    KHANH_HOA("Khánh Hòa"),
    LAI_CHAU("Lai Châu"),
    LAM_DONG("Lâm Đồng"),
    LANG_SON("Lạng Sơn"),
    LAO_CAI("Lào Cai"),
    NGHE_AN("Nghệ An"),
    NINH_BINH("Ninh Bình"),
    PHU_THO("Phú Thọ"),
    QUANG_NGAI("Quảng Ngãi"),
    QUANG_NINH("Quảng Ninh"),
    QUANG_TRI("Quảng Trị"),
    SON_LA("Sơn La"),
    TAY_NINH("Tây Ninh"),
    THAI_NGUYEN("Thái Nguyên"),
    THANH_HOA("Thanh Hóa"),
    TUYEN_QUANG("Tuyên Quang"),
    VINH_LONG("Vĩnh Long");

    private final String label;
}
