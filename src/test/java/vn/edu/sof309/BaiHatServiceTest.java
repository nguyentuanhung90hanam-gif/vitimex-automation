package vn.edu.sof309;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BaiHatServiceTest {
    private BaiHatService baiHatService;

    @BeforeEach
    void setUp() {
        baiHatService = new BaiHatService();
    }

    @Test
    void chapNhanThoiLuongTaiBienDuoiHaiPhut() {
        assertAccepted(songWithDuration(2.0f));
    }

    @Test
    void tuChoiThoiLuongNgayDuoiHaiPhut() {
        assertRejected(songWithDuration(Math.nextDown(2.0f)));
    }

    @Test
    void chapNhanThoiLuongTaiBienTrenNamPhutMuoiChinGiay() {
        assertAccepted(songWithDuration(5.0f + 59.0f / 60.0f));
    }

    @Test
    void tuChoiThoiLuongNgayTrenNamPhutMuoiChinGiay() {
        float thoiLuongTrenBien = Math.nextUp(5.0f + 59.0f / 60.0f);
        assertRejected(songWithDuration(thoiLuongTrenBien));
    }

    @Test
    void chapNhanThoiLuongNamGiuaKhoang() {
        assertAccepted(songWithDuration(3.5f));
    }

    @Test
    void tuChoiMaNull() {
        BaiHat baiHat = baiHatHopLe();
        baiHat.setMa(null);
        assertRejected(baiHat);
    }

    @Test
    void tuChoiMaRong() {
        BaiHat baiHat = baiHatHopLe();
        baiHat.setMa("");
        assertRejected(baiHat);
    }

    @Test
    void tuChoiMaChiCoKhoangTrang() {
        BaiHat baiHat = baiHatHopLe();
        baiHat.setMa(" \t ");
        assertRejected(baiHat);
    }

    @Test
    void tuChoiTenNull() {
        BaiHat baiHat = baiHatHopLe();
        baiHat.setTen(null);
        assertRejected(baiHat);
    }

    @Test
    void tuChoiTenRong() {
        BaiHat baiHat = baiHatHopLe();
        baiHat.setTen("");
        assertRejected(baiHat);
    }

    @Test
    void tuChoiTenChiCoKhoangTrang() {
        BaiHat baiHat = baiHatHopLe();
        baiHat.setTen(" \t ");
        assertRejected(baiHat);
    }

    @Test
    void tuChoiTenCaSiNull() {
        BaiHat baiHat = baiHatHopLe();
        baiHat.setTenCaSi(null);
        assertRejected(baiHat);
    }

    @Test
    void tuChoiTenCaSiRong() {
        BaiHat baiHat = baiHatHopLe();
        baiHat.setTenCaSi("");
        assertRejected(baiHat);
    }

    @Test
    void tuChoiTenCaSiChiCoKhoangTrang() {
        BaiHat baiHat = baiHatHopLe();
        baiHat.setTenCaSi(" \t ");
        assertRejected(baiHat);
    }

    @Test
    void tuChoiTheLoaiNull() {
        BaiHat baiHat = baiHatHopLe();
        baiHat.setTheLoai(null);
        assertRejected(baiHat);
    }

    @Test
    void tuChoiTheLoaiRong() {
        BaiHat baiHat = baiHatHopLe();
        baiHat.setTheLoai("");
        assertRejected(baiHat);
    }

    @Test
    void tuChoiTheLoaiChiCoKhoangTrang() {
        BaiHat baiHat = baiHatHopLe();
        baiHat.setTheLoai(" \t ");
        assertRejected(baiHat);
    }

    @Test
    void themBaiHatHopLe() {
        BaiHat baiHat = baiHatHopLe();

        baiHatService.themBaiHat(baiHat);

        assertEquals(1, baiHatService.getDanhSachBaiHat().size());
        assertEquals(baiHat, baiHatService.getDanhSachBaiHat().get(0));
    }

    private void assertAccepted(BaiHat baiHat) {
        baiHatService.themBaiHat(baiHat);
        assertEquals(1, baiHatService.getDanhSachBaiHat().size());
    }

    private void assertRejected(BaiHat baiHat) {
        assertThrows(IllegalArgumentException.class,
                () -> baiHatService.themBaiHat(baiHat));
        assertTrue(baiHatService.getDanhSachBaiHat().isEmpty());
    }

    private BaiHat songWithDuration(float thoiLuong) {
        return new BaiHat("BH01", "Bài hát mẫu", "Ca sĩ mẫu", thoiLuong, "Pop");
    }

    private BaiHat baiHatHopLe() {
        return songWithDuration(3.5f);
    }
}
