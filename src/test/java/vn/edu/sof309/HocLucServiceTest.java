package vn.edu.sof309;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HocLucServiceTest {
    private HocLucService hocLucService;

    @BeforeEach
    void setUp() {
        hocLucService = new HocLucService();
    }

    @Test
    void diemDaiDienPhanVungYeu() {
        assertEquals("Yếu", hocLucService.xepLoai(2.5f));
    }

    @Test
    void diemNgayDuoiNamLaYeu() {
        assertEquals("Yếu", hocLucService.xepLoai(Math.nextDown(5.0f)));
    }

    @Test
    void diemNamLaTrungBinh() {
        assertEquals("Trung bình", hocLucService.xepLoai(5.0f));
    }

    @Test
    void diemDaiDienPhanVungTrungBinh() {
        assertEquals("Trung bình", hocLucService.xepLoai(6.0f));
    }

    @Test
    void diemNgayDuoiBayLaTrungBinh() {
        assertEquals("Trung bình", hocLucService.xepLoai(Math.nextDown(7.0f)));
    }

    @Test
    void diemBayLaGioi() {
        assertEquals("Giỏi", hocLucService.xepLoai(7.0f));
    }

    @Test
    void diemDaiDienPhanVungGioi() {
        assertEquals("Giỏi", hocLucService.xepLoai(8.0f));
    }

    @Test
    void diemNgayDuoiChinLaGioi() {
        assertEquals("Giỏi", hocLucService.xepLoai(Math.nextDown(9.0f)));
    }

    @Test
    void diemChinLaXuatSac() {
        assertEquals("Xuất sắc", hocLucService.xepLoai(9.0f));
    }

    @Test
    void diemDaiDienPhanVungXuatSac() {
        assertEquals("Xuất sắc", hocLucService.xepLoai(9.5f));
    }
}
