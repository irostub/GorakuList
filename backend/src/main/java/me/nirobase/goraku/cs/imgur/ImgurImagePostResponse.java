package me.nirobase.goraku.cs.imgur;

/** Imgur 업로드 응답 중 쓰는 부분만(data.link). */
public record ImgurImagePostResponse(Data data) {
    public record Data(String link) {
    }
}
