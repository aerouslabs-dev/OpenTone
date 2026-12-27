import SwiftUI

struct ContentView: View {
    @State private var selectedTab = 0

    var body: some View {
        TabView(selection: $selectedTab) {
            NavigationStack {
                VStack(spacing: 16) {
                    Text("OpenTone 5.0")
                        .font(.largeTitle.bold())
                        .foregroundColor(Color(red: 11 / 255, green: 26 / 255, blue: 46 / 255))
                    Text("Maintained & made by Aerous Labs • Developed by Ahnaf Islam Rafi")
                        .font(.footnote)
                        .foregroundColor(.secondary)
                        .multilineTextAlignment(.center)
                        .padding(.horizontal, 24)
                }
                .navigationTitle("Home")
            }
            .tabItem { Label("Home", systemImage: "house.fill") }
            .tag(0)

            NavigationStack {
                Text("Search OpenTone")
                    .navigationTitle("Search")
            }
            .tabItem { Label("Search", systemImage: "magnifyingglass") }
            .tag(1)

            NavigationStack {
                Text("Library")
                    .navigationTitle("Library")
            }
            .tabItem { Label("Library", systemImage: "music.note.list") }
            .tag(2)
        }
        .tint(Color(red: 12 / 255, green: 163 / 255, blue: 150 / 255))
    }
}
