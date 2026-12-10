package vn.edu.sof309;

public class HocLucService {

    public String xepLoai(float diem) {
        if (diem >= 9.0f) {
            return "Xuất sắc";
        }
        if (diem >= 7.0f) {
            return "Giỏi";
        }
        if (diem >= 5.0f) {
            return "Trung bình";
        }
        return "Yếu";
    }
}
