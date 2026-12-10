package vn.edu.sof309;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class BaiHatService {
    private static final float THOI_LUONG_TOI_THIEU = 2.0f;
    private static final float THOI_LUONG_TOI_DA = 5.0f + 59.0f / 60.0f;

    private final List<BaiHat> danhSachBaiHat = new ArrayList<>();

    public void themBaiHat(BaiHat baiHat) {
        kiemTraThongTin(baiHat);
        danhSachBaiHat.add(baiHat);
    }

    public List<BaiHat> getDanhSachBaiHat() {
        return Collections.unmodifiableList(new ArrayList<>(danhSachBaiHat));
    }

    private void kiemTraThongTin(BaiHat baiHat) {
        if (baiHat == null) {
            throw new IllegalArgumentException("Bài hát không được null.");
        }
        if (laTrong(baiHat.getMa())) {
            throw new IllegalArgumentException("Mã bài hát không được để trống.");
        }
        if (laTrong(baiHat.getTen())) {
            throw new IllegalArgumentException("Tên bài hát không được để trống.");
        }
        if (laTrong(baiHat.getTenCaSi())) {
            throw new IllegalArgumentException("Tên ca sĩ không được để trống.");
        }
        if (laTrong(baiHat.getTheLoai())) {
            throw new IllegalArgumentException("Thể loại không được để trống.");
        }
        if (baiHat.getThoiLuong() < THOI_LUONG_TOI_THIEU
                || baiHat.getThoiLuong() > THOI_LUONG_TOI_DA) {
            throw new IllegalArgumentException("Thời lượng phải từ 2:00 đến 5:59 phút.");
        }
    }

    private boolean laTrong(String giaTri) {
        return giaTri == null || giaTri.isBlank();
    }
}
