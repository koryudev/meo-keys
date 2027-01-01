import Foundation

enum Telex {
    struct Edit: Equatable {
        let delete: Int
        let insert: String
    }

    private struct Nucleus {
        let range: Range<Int>
        let closed: Bool
    }

    private static let vowels = [
        "aáàảãạ", "ăắằẳẵặ", "âấầẩẫậ", "eéèẻẽẹ", "êếềểễệ", "iíìỉĩị",
        "oóòỏõọ", "ôốồổỗộ", "ơớờởỡợ", "uúùủũụ", "ưứừửữự", "yýỳỷỹỵ"
    ].map(Array.init)
    private static let lookup: [Character: (family: Int, tone: Int)] = {
        var result: [Character: (Int, Int)] = [:]
        for (family, row) in vowels.enumerated() {
            for (tone, value) in row.enumerated() { result[value] = (family, tone) }
        }
        return result
    }()
    private static let ascii = Set("abcdefghijklmnopqrstuvwxyz")
    private static let codas: Set<String> = ["", "c", "ch", "m", "n", "ng", "nh", "p", "t"]

    private static func lower(_ value: Character) -> Character {
        value.lowercased().first ?? value
    }

    private static func isLetter(_ value: Character) -> Bool {
        let value = lower(value)
        return ascii.contains(value) || value == "đ" || lookup[value] != nil
    }

    private static func set(_ word: inout [Character], _ index: Int, _ value: Character) {
        word[index] = word[index].isUppercase ? value.uppercased().first ?? value : value
    }

    private static func difference(_ before: [Character], _ after: [Character]) -> Edit {
        let prefix = zip(before, after).prefix { $0.0 == $0.1 }.count
        return Edit(delete: before.count - prefix, insert: String(after.dropFirst(prefix)))
    }

    static func apply(context: String, key: String) -> Edit {
        let literal = Edit(delete: 0, insert: key)
        guard key.count == 1, let input = key.first, ascii.contains(lower(input)) else { return literal }
        let word = Array(context.reversed().prefix(while: isLetter).reversed())
        guard !word.isEmpty else { return literal }
        var base = word
        var tone = 0
        for index in base.indices {
            guard let found = lookup[lower(base[index])], found.tone > 0 else { continue }
            if tone != 0 { return literal }
            tone = found.tone
            set(&base, index, vowels[found.family][0])
        }

        let unmarked = base.map(lower)
        let current = nucleus(unmarked)
        let command = lower(input)
        if let newTone = Array("sfrxj").firstIndex(of: command), let current {
            if tone == newTone + 1 { base.append(input) }
            else { restore(newTone + 1, to: &base, nucleus: current) }
            return difference(word, base)
        }
        if command == "z", current != nil || unmarked == ["đ"] {
            let basic = Array("aaeooud")
            for index in base.indices {
                if let shape = Array("ăâêôơưđ").firstIndex(of: unmarked[index]) {
                    set(&base, index, basic[shape])
                }
            }
            if word != base { return difference(word, base) }
        }

        let change: Int
        if command == "d", (base.count == 1 || current != nil), let first = unmarked.first, "dđ".contains(first) {
            set(&base, 0, first == "d" ? "đ" : "d")
            change = first == "d" ? 1 : -1
        } else if let current {
            change = shape(&base, lower: unmarked, nucleus: current, command: command)
        } else {
            change = 0
        }

        if change <= 0 { base.append(input) }
        if change == 0, let current, current.range.upperBound == unmarked.count, nucleus(base.map(lower)) != nil {
            switch String(unmarked[current.range]) {
            case "uơ": set(&base, current.range.lowerBound, "ư")
            case "ưo": set(&base, current.range.lowerBound + 1, "ơ")
            default: break
            }
        }
        if tone > 0 {
            if let updated = nucleus(base.map(lower)) { restore(tone, to: &base, nucleus: updated) }
            else if change != 0, let current { restore(tone, to: &base, nucleus: current) }
            else { return literal }
        }
        return difference(word, base)
    }

    // 1 applies a shape, -1 escapes a repeated shape, and 0 leaves the key literal.
    private static func shape(_ word: inout [Character], lower: [Character], nucleus: Nucleus, command: Character) -> Int {
        let range = nucleus.range
        if command == "w", range.count >= 2 {
            for index in stride(from: range.upperBound - 2, through: range.lowerBound, by: -1) {
                let pair = String(lower[index...index + 1])
                let openUo = index == range.lowerBound && index + 2 == lower.count
                    && ["h", "kh", "th"].contains(String(lower[..<index]))
                if openUo, pair == "uơ" {
                    set(&word, index + 1, "o")
                    return -1
                }
                switch pair {
                case "ua", "ưa", "uu", "ưu":
                    let repeated = pair.first == "ư"
                    set(&word, index, repeated ? "u" : "ư")
                    return repeated ? -1 : 1
                case "uo", "uô", "uơ", "ưo":
                    if !openUo || pair.first == "ư" { set(&word, index, "ư") }
                    set(&word, index + 1, "ơ")
                    return 1
                case "ươ":
                    set(&word, index, "u")
                    set(&word, index + 1, "o")
                    return -1
                default: break
                }
            }
        }

        let choices: (plain: [Character], shaped: [Character], tails: String)
        switch command {
        case "a": choices = (["a"], ["â"], "uy")
        case "e": choices = (["e"], ["ê"], "u")
        case "o": choices = (["o"], ["ô"], "i")
        case "w": choices = (Array("aou"), Array("ăơư"), "ioy")
        default: return 0
        }
        let first = max(range.lowerBound, range.upperBound - (choices.tails.contains(lower[range.upperBound - 1]) ? 2 : 1))
        for index in (first..<range.upperBound).reversed() {
            if let from = choices.plain.firstIndex(of: lower[index]) {
                set(&word, index, choices.shaped[from])
                return 1
            }
            if let from = choices.shaped.firstIndex(of: lower[index]) {
                set(&word, index, choices.plain[from])
                return -1
            }
        }
        return 0
    }

    private static func nucleus(_ word: [Character]) -> Nucleus? {
        guard var first = word.firstIndex(where: { lookup[$0] != nil }) else { return nil }
        let end = word[first...].firstIndex(where: { lookup[$0] == nil }) ?? word.count
        guard codas.contains(String(word[end...])) else { return nil }
        if first == 1, (word.starts(with: "qu") || (word.starts(with: "gi") && end - first > 1)) { first += 1 }
        guard first < end, end - first <= 3 else { return nil }
        return Nucleus(range: first..<end, closed: end < word.count)
    }

    private static func restore(_ tone: Int, to word: inout [Character], nucleus: Nucleus) {
        let range = nucleus.range
        let shaped = range.last { "ăâêôơ".contains(lower(word[$0])) }
        let second = range.count == 3 || (range.count == 2 && nucleus.closed)
        let index = shaped ?? (range.lowerBound + (second ? 1 : 0))
        guard let found = lookup[lower(word[index])] else { return }
        set(&word, index, vowels[found.family][tone])
    }
}
