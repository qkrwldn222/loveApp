import WidgetKit
import SwiftUI

/// 앱(ExtensionStorage)이 App Group UserDefaults에 넣어준 커플 데이터.
/// 위젯은 날짜 계산만 한다 — 네트워크·로그인 없음.
struct CoupleData {
    static let suite = "group.com.loveapp.couple"

    let coupleName: String
    let startedOn: Date?
    let anniversaryTitle: String?
    let anniversaryDate: Date?

    static func load() -> CoupleData {
        let defaults = UserDefaults(suiteName: suite)
        let formatter = DateFormatter()
        formatter.dateFormat = "yyyy-MM-dd"
        formatter.timeZone = TimeZone.current

        func date(_ key: String) -> Date? {
            guard let raw = defaults?.string(forKey: key) else { return nil }
            return formatter.date(from: raw)
        }
        return CoupleData(
            coupleName: defaults?.string(forKey: "coupleName") ?? "우리",
            startedOn: date("startedOn"),
            anniversaryTitle: defaults?.string(forKey: "anniversaryTitle"),
            anniversaryDate: date("anniversaryDate")
        )
    }
}

struct DdayEntry: TimelineEntry {
    let date: Date
    let coupleName: String
    /// 사귄 지 N일 (첫날 = 1일). 데이터 없으면 nil.
    let daysTogether: Int?
    let anniversaryTitle: String?
    let anniversaryDday: Int?
}

struct DdayProvider: TimelineProvider {
    func placeholder(in context: Context) -> DdayEntry {
        DdayEntry(date: .now, coupleName: "지우 ❤ 규정", daysTogether: 100,
                  anniversaryTitle: "200일 💕", anniversaryDday: 100)
    }

    func getSnapshot(in context: Context, completion: @escaping (DdayEntry) -> Void) {
        completion(entry(for: .now))
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<DdayEntry>) -> Void) {
        // 오늘 + 이후 6일, 매일 자정 갱신 — 앱을 안 열어도 D-day가 맞게 굴러간다
        let calendar = Calendar.current
        var entries: [DdayEntry] = [entry(for: .now)]
        for offset in 1...6 {
            if let midnight = calendar.date(byAdding: .day, value: offset,
                                            to: calendar.startOfDay(for: .now)) {
                entries.append(entry(for: midnight))
            }
        }
        completion(Timeline(entries: entries, policy: .atEnd))
    }

    private func entry(for date: Date) -> DdayEntry {
        let data = CoupleData.load()
        let calendar = Calendar.current

        var days: Int? = nil
        if let started = data.startedOn {
            let diff = calendar.dateComponents(
                [.day], from: calendar.startOfDay(for: started),
                to: calendar.startOfDay(for: date)).day ?? 0
            days = diff + 1
        }
        var dday: Int? = nil
        if let anniv = data.anniversaryDate {
            let diff = calendar.dateComponents(
                [.day], from: calendar.startOfDay(for: date),
                to: calendar.startOfDay(for: anniv)).day ?? 0
            dday = diff >= 0 ? diff : nil
        }
        return DdayEntry(date: date, coupleName: data.coupleName, daysTogether: days,
                         anniversaryTitle: dday == nil ? nil : data.anniversaryTitle,
                         anniversaryDday: dday)
    }
}

struct DdayWidgetView: View {
    var entry: DdayEntry
    @Environment(\.widgetFamily) var family

    private let accent = Color(red: 0.73, green: 0.37, blue: 0.37)

    var body: some View {
        VStack(spacing: 4) {
            Text(entry.coupleName)
                .font(.caption)
                .foregroundStyle(.secondary)
                .lineLimit(1)

            if let days = entry.daysTogether {
                Text("\(days)일째")
                    .font(family == .systemSmall ? .title2 : .largeTitle)
                    .fontWeight(.heavy)
                    .foregroundStyle(accent)
                Text("함께하는 중 ❤")
                    .font(.caption2)
                    .foregroundStyle(.secondary)
            } else {
                Text("앱을 열어 연결해주세요")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }

            if let title = entry.anniversaryTitle, let dday = entry.anniversaryDday {
                Text(dday == 0 ? "오늘 \(title)" : "\(title) D-\(dday)")
                    .font(.caption2)
                    .fontWeight(.semibold)
                    .padding(.horizontal, 8)
                    .padding(.vertical, 3)
                    .background(accent.opacity(0.14), in: Capsule())
                    .foregroundStyle(accent)
            }
        }
        .containerBackground(for: .widget) {
            Color(.systemBackground)
        }
    }
}

struct DdayWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "DdayWidget", provider: DdayProvider()) { entry in
            DdayWidgetView(entry: entry)
        }
        .configurationDisplayName("우리 D-day")
        .description("함께한 날과 다가오는 기념일을 홈 화면에서 바로 봐요.")
        .supportedFamilies([.systemSmall, .systemMedium])
    }
}

@main
struct DdayWidgetBundle: WidgetBundle {
    var body: some Widget {
        DdayWidget()
    }
}
