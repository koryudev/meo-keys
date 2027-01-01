import Foundation

@main
struct TelexCheck {
    static func main() throws {
        let cases = try String(contentsOfFile: CommandLine.arguments[1], encoding: .utf8)
            .split(separator: "\n")
        let contexts = CommandLine.arguments.count > 2
        let trace = CommandLine.arguments.count > 3 && CommandLine.arguments[3] == "trace"
        for row in cases {
            let columns = row.split(separator: "\t", omittingEmptySubsequences: false)
            let text = contexts ? insert(String(columns[0]), String(columns[1])) : columns[0].reduce("") {
                insert($0, String($1))
            }
            if trace { print(text.precomposedStringWithCanonicalMapping) }
            else { precondition(text == String(columns[contexts ? 2 : 1]), "\(row): got \(text)") }
        }
        if !trace { print("iOS/Swift: \(cases.count) cases verified.") }
    }

    private static func insert(_ text: String, _ key: String) -> String {
        let context = String(text.suffix(64))
        let edit = Telex.apply(context: context, key: key)
        precondition((0...context.count).contains(edit.delete), "Edit exceeds document context")
        return String(text.dropLast(edit.delete)) + edit.insert
    }
}
