import SwiftUI

struct ChatListView: View {
    var body: some View {
        NavigationStack {
            Text("Metots iOS SwiftUI Client")
                .foregroundColor(.white)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(Color.black)
                .navigationTitle("Metots")
        }
    }
}
