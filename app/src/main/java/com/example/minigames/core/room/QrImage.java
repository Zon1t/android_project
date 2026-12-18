package com.example.minigames.core.room;

import android.graphics.Bitmap;
import android.graphics.Color;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

/** 글자를 QR 그림으로 만든다. ZXing 라이브러리가 검은 칸과 흰 칸의 배치를 계산해 준다. */
final class QrImage {

    private QrImage() {
    }

    static Bitmap create(String text, int sizePx) {
        BitMatrix matrix;
        try {
            matrix = new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, sizePx, sizePx);
        } catch (WriterException e) {
            // 짧은 글자라 실패할 일이 없다. 생기면 코드가 잘못된 것이다.
            throw new IllegalStateException("QR을 만들지 못했다: " + text, e);
        }
        // 칸마다 검은색 또는 흰색 점을 찍는다.
        int[] pixels = new int[sizePx * sizePx];
        for (int y = 0; y < sizePx; y++) {
            for (int x = 0; x < sizePx; x++) {
                pixels[y * sizePx + x] = matrix.get(x, y) ? Color.BLACK : Color.WHITE;
            }
        }
        return Bitmap.createBitmap(pixels, sizePx, sizePx, Bitmap.Config.RGB_565);
    }
}
