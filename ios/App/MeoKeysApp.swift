import SwiftUI

@main
struct MeoKeysApp: App {
    var body: some Scene {
        WindowGroup { GuideView() }
    }
}

private struct GuideView: View {
    @State private var sample = ""
    @FocusState private var editing: Bool
    private let ink = Color(red: 0.125, green: 0.129, blue: 0.169)
    private let muted = Color(red: 0.36, green: 0.27, blue: 0.34)
    private let rose = Color(red: 0.64, green: 0.22, blue: 0.38)

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                Image("CatMark")
                    .resizable()
                    .frame(width: 62, height: 62)
                    .clipShape(RoundedRectangle(cornerRadius: 17))
                    .accessibilityHidden(true)
                Text("Mèo Keys").font(.largeTitle.weight(.heavy)).accessibilityAddTraits(.isHeader)
                Text("Bàn phím mèo cho tiếng Việt và tiếng Anh. Mèo chạm theo từng phím bạn gõ.")
                    .foregroundStyle(muted)
                VStack(alignment: .leading, spacing: 8) {
                    Label("Vào Cài đặt → Cài đặt chung → Bàn phím → Bàn phím.", systemImage: "1.circle")
                    Label("Chọn Thêm bàn phím mới, rồi chọn Mèo Keys.", systemImage: "2.circle")
                    Label("Chạm ô gõ thử, rồi giữ biểu tượng quả địa cầu và chọn Mèo Keys.", systemImage: "3.circle")
                }
                .font(.subheadline)
                .padding(15)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(Color(red: 0.98, green: 0.88, blue: 0.92), in: RoundedRectangle(cornerRadius: 15))
                .padding(.vertical, 5)

                Text("Gõ thử").font(.title3.bold()).accessibilityAddTraits(.isHeader)
                ZStack(alignment: .topLeading) {
                    if sample.isEmpty {
                        Text("Ví dụ: Chaof banj")
                            .foregroundStyle(muted)
                            .padding(.leading, 13)
                            .padding(.top, 13)
                            .accessibilityHidden(true)
                    }
                    TextEditor(text: $sample)
                        .padding(6)
                        .scrollContentBackground(.hidden)
                        .focused($editing)
                        .accessibilityLabel("Ô gõ thử Mèo Keys")
                }
                .frame(height: 88)
                .background(.white, in: RoundedRectangle(cornerRadius: 14))
                Text("VI dùng Telex. Chạm VI để chuyển sang EN.")
                Text("Chạm nút tên linh vật ở đầu bàn phím để đổi nhân vật.")
                Text("Xử lý trên thiết bị. Mèo Keys không lưu hoặc gửi nội dung bạn gõ.")
            }
            .foregroundStyle(ink)
            .tint(rose)
            .padding(24)
            .frame(maxWidth: 560)
            .frame(maxWidth: .infinity)
        }
        .background(Color(red: 1, green: 0.97, blue: 0.98).ignoresSafeArea())
        .environment(\.colorScheme, .light)
        .scrollDismissesKeyboard(.interactively)
    }
}
