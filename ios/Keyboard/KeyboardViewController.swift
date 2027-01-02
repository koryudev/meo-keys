import UIKit

private final class KeyButton: UIButton {
    private let cap = CALayer()
    var fill = UIColor.white { didSet { updateCapColor() } }
    var capInset = CGSize(width: 2, height: 3)
    var touchInset = UIEdgeInsets.zero
    var accessibleAction: (() -> Void)?

    override init(frame: CGRect) {
        super.init(frame: frame)
        cap.cornerRadius = 8
        cap.shadowColor = UIColor.black.cgColor
        cap.shadowOffset = CGSize(width: 0, height: 1)
        cap.shadowOpacity = 0.18
        cap.shadowRadius = 0
        layer.insertSublayer(cap, at: 0)
        updateCapColor()
    }

    required init?(coder: NSCoder) { nil }

    override func layoutSubviews() {
        super.layoutSubviews()
        cap.frame = bounds.inset(by: UIEdgeInsets(
            top: max(capInset.height, touchInset.top), left: max(capInset.width, touchInset.left),
            bottom: capInset.height, right: max(capInset.width, touchInset.right)))
    }

    override func point(inside point: CGPoint, with event: UIEvent?) -> Bool {
        super.point(inside: point, with: event) && bounds.inset(by: touchInset).contains(point)
    }

    override var isHighlighted: Bool {
        didSet { updateCapColor() }
    }

    private func updateCapColor() {
        CATransaction.begin()
        CATransaction.setDisableActions(true)
        let color = isHighlighted ? UIColor(red: 0.96, green: 0.66, blue: 0.76, alpha: 1) : fill
        cap.backgroundColor = color.cgColor
        CATransaction.commit()
    }

    override func accessibilityActivate() -> Bool {
        guard let accessibleAction else { return super.accessibilityActivate() }
        accessibleAction()
        return true
    }
}

private final class KeyboardInputView: UIInputView, UIInputViewAudioFeedback {
    var enableInputClicksWhenVisible: Bool { true }
}

final class KeyboardViewController: UIInputViewController {
    private struct Key {
        let id: String
        let title: String
        var label: String? = nil
        var weight: CGFloat = 1
        var color: UIColor = .white
        var size: CGFloat = 21
    }

    private static let ink = UIColor(red: 0.125, green: 0.129, blue: 0.169, alpha: 1)
    private static let panel = UIColor(red: 0.878, green: 0.882, blue: 0.91, alpha: 1)
    private static let function = UIColor(red: 0.788, green: 0.796, blue: 0.835, alpha: 1)
    private static let rose = UIColor(red: 0.639, green: 0.224, blue: 0.376, alpha: 1)
    private static let pink = UIColor(red: 0.96, green: 0.84, blue: 0.89, alpha: 1)
    private static let portraitHeight: CGFloat = 292
    private static let emojiRows = [
        "😀 😄 😂 🤣 😊 😍 🤗 😘 😉 😎",
        "😇 😭 😮 😅 😆 😋 🤔 🙃 😴 😡",
        "👍 🙌 👏 🙏 💪 ❤️ ✨ 🔥 🎉"
    ]

    private let stack = UIStackView()
    private let mascot = CatOverlay(frame: .zero)
    private let toolbar = UIStackView()
    private let languageButton = KeyButton(frame: .zero)
    private let keyFeedback = UIImpactFeedbackGenerator(style: .light)
    private let mascotButton = KeyButton(frame: .zero)
    private var letterButtons: [(button: KeyButton, value: String)] = []
    private weak var shiftButton: KeyButton?
    private var height: NSLayoutConstraint?
    private var toolbarHeight: NSLayoutConstraint?
    private var compact = false
    private var shownGlobe = false
    private var vietnamese = true
    private var layer = 0
    private var emojiOpen = false
    private var shifted = false
    private var capsLock = false
    private var lastShift = -1.0
    private var deleteTimer: Timer?
    private var deleteButton: UIButton?
    private var deleteRepeated = false
    private var enterLabel = "↵"
    private var inputType = UIKeyboardType.default

    override func loadView() {
        inputView = KeyboardInputView(frame: .zero, inputViewStyle: .keyboard)
    }

    override func viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = Self.panel
        view.clipsToBounds = true
        stack.axis = .vertical
        stack.spacing = 0
        stack.translatesAutoresizingMaskIntoConstraints = false
        mascot.translatesAutoresizingMaskIntoConstraints = false
        mascot.isUserInteractionEnabled = false
        mascot.isAccessibilityElement = false
        view.addSubview(stack)
        view.addSubview(mascot)
        configureToolbar()
        let height = view.heightAnchor.constraint(equalToConstant: Self.portraitHeight)
        height.priority = UILayoutPriority(999)
        self.height = height
        NSLayoutConstraint.activate([
            height,
            stack.leadingAnchor.constraint(equalTo: view.safeAreaLayoutGuide.leadingAnchor, constant: 5),
            stack.trailingAnchor.constraint(equalTo: view.safeAreaLayoutGuide.trailingAnchor, constant: -5),
            stack.topAnchor.constraint(equalTo: view.topAnchor),
            stack.bottomAnchor.constraint(equalTo: view.bottomAnchor, constant: -8),
            mascot.leadingAnchor.constraint(equalTo: view.safeAreaLayoutGuide.leadingAnchor),
            mascot.trailingAnchor.constraint(equalTo: view.safeAreaLayoutGuide.trailingAnchor),
            mascot.topAnchor.constraint(equalTo: view.topAnchor),
            mascot.bottomAnchor.constraint(equalTo: view.bottomAnchor)
        ])
        rebuild()
    }

    override func viewWillAppear(_ animated: Bool) {
        super.viewWillAppear(animated)
        shifted = false
        capsLock = false
        lastShift = -1
        inputType = textDocumentProxy.keyboardType ?? .default
        resetLayer()
        enterLabel = returnLabel()
        mascot.start()
        rebuild()
    }

    override func viewDidDisappear(_ animated: Bool) {
        super.viewDidDisappear(animated)
        stopDelete()
        mascot.stop()
    }

    override func viewDidLayoutSubviews() {
        super.viewDidLayoutSubviews()
        let horizontal = traitCollection.verticalSizeClass == .compact
        if horizontal != compact || shownGlobe != needsInputModeSwitchKey {
            compact = horizontal
            height?.constant = compact ? 224 : Self.portraitHeight
            mascot.headHeight = compact ? 17 : 23
            rebuild()
        }
    }

    override func textDidChange(_ textInput: UITextInput?) {
        super.textDidChange(textInput)
        let title = returnLabel()
        let type = textDocumentProxy.keyboardType ?? .default
        guard isViewLoaded, title != enterLabel || type != inputType else { return }
        if type != inputType {
            inputType = type
            resetLayer()
        }
        enterLabel = title
        stopDelete()
        rebuild()
    }

    private var emojiAllowed: Bool {
        ![UIKeyboardType.numberPad, .decimalPad, .asciiCapableNumberPad, .numbersAndPunctuation,
          .phonePad, .namePhonePad, .asciiCapable].contains(inputType)
    }

    private func resetLayer() {
        emojiOpen = false
        layer = [.numberPad, .decimalPad, .asciiCapableNumberPad, .numbersAndPunctuation].contains(inputType) ? 1 : 0
    }

    private func returnLabel() -> String {
        switch textDocumentProxy.returnKeyType {
        case .go: return "Đi"
        case .send: return "Gửi"
        case .search, .google, .yahoo: return "Tìm"
        case .next: return "Tiếp"
        case .done: return "Xong"
        case .join: return "Vào"
        case .continue: return "Tiếp"
        default: return "↵"
        }
    }

    private func letterKeys(_ row: String) -> [Key] {
        row.split(separator: " ").map { Key(id: String($0), title: String($0), size: compact ? 17 : 21) }
    }

    private func reflectShift() {
        guard let shiftButton else { return }
        shiftButton.setTitle(capsLock ? "⇪" : "⇧", for: .normal)
        shiftButton.accessibilityLabel = capsLock ? "Khóa chữ hoa" : "Chữ hoa"
        shiftButton.fill = shifted ? Self.pink : Self.function
        for (button, value) in letterButtons {
            let title = shifted ? value.uppercased() : value
            button.setTitle(title, for: .normal)
            button.accessibilityLabel = title
        }
    }

    private func reflectLanguage() {
        languageButton.setTitle(vietnamese ? " VI" : " EN", for: .normal)
        languageButton.accessibilityLabel = vietnamese
            ? "Tiếng Việt Telex. Chạm để chuyển sang tiếng Anh"
            : "Tiếng Anh. Chạm để chuyển sang tiếng Việt Telex"
    }

    private func configureToolbar() {
        mascot.mascot = Mascot(rawValue: UserDefaults.standard.string(forKey: "mascot") ?? "") ?? .cat
        toolbar.axis = .horizontal
        toolbar.alignment = .center
        toolbar.spacing = 9
        toolbar.isLayoutMarginsRelativeArrangement = true
        toolbar.layoutMargins = UIEdgeInsets(top: 0, left: 8, bottom: 0, right: 0)
        mascotButton.titleLabel?.font = .systemFont(ofSize: 12, weight: .semibold)
        mascotButton.setTitleColor(Self.ink, for: .normal)
        mascotButton.fill = UIColor(red: 0.97, green: 0.91, blue: 0.93, alpha: 1)
        mascotButton.capInset = .zero
        mascotButton.addAction(UIAction { [weak self] _ in
            guard let self else { return }
            self.mascot.mascot = self.mascot.mascot.next
            UserDefaults.standard.set(self.mascot.mascot.rawValue, forKey: "mascot")
            self.reflectMascot()
        }, for: .touchUpInside)
        toolbar.addArrangedSubview(mascotButton)
        toolbar.addArrangedSubview(languageButton)
        toolbar.addArrangedSubview(UIView())
        mascotButton.widthAnchor.constraint(equalToConstant: 104).isActive = true
        mascotButton.heightAnchor.constraint(equalToConstant: 27).isActive = true
        languageButton.titleLabel?.font = .systemFont(ofSize: 12, weight: .semibold)
        languageButton.setTitleColor(Self.ink, for: .normal)
        languageButton.tintColor = Self.ink
        languageButton.setImage(UIImage(systemName: "character.bubble",
            withConfiguration: UIImage.SymbolConfiguration(pointSize: 14)), for: .normal)
        languageButton.fill = UIColor(red: 0.94, green: 0.9, blue: 0.93, alpha: 1)
        languageButton.capInset = .zero
        languageButton.widthAnchor.constraint(equalToConstant: 62).isActive = true
        languageButton.heightAnchor.constraint(equalToConstant: 27).isActive = true
        languageButton.addAction(UIAction { [weak self] _ in
            guard let self else { return }
            self.playKeyFeedback()
            self.vietnamese.toggle()
            self.reflectLanguage()
        }, for: .touchUpInside)
        reflectMascot()
    }

    private func reflectMascot() {
        let name = mascot.mascot.label
        mascotButton.setTitle("\(name) ↻", for: .normal)
        mascotButton.accessibilityLabel = "Đổi linh vật. Hiện tại là \(name)"
    }

    private func rebuild() {
        stopDelete()
        shownGlobe = needsInputModeSwitchKey
        letterButtons.removeAll(keepingCapacity: true)
        shiftButton = nil
        for child in stack.arrangedSubviews {
            stack.removeArrangedSubview(child)
            child.removeFromSuperview()
        }
        stack.addArrangedSubview(toolbar)
        if let toolbarHeight {
            toolbarHeight.constant = compact ? 29 : 38
        } else {
            let constraint = toolbar.heightAnchor.constraint(equalToConstant: compact ? 29 : 38)
            constraint.isActive = true
            toolbarHeight = constraint
        }
        let letters = emojiOpen ? Self.emojiRows : [
            ["q w e r t y u i o p", "a s d f g h j k l", "z x c v b n m"],
            ["1 2 3 4 5 6 7 8 9 0", "- / : ; ( ) ₫ & @ \"", "' ? ! + = * #"],
            ["[ ] { } < > \\ | %", "~ ` ^ _ € £ ¥ • …", "© ® ° § “ ” ’"]
        ][layer]
        let modifier = layer == 0
            ? Key(id: "shift", title: capsLock ? "⇪" : "⇧", label: capsLock ? "Khóa chữ hoa" : "Chữ hoa", weight: 1.5, color: shifted ? Self.pink : Self.function)
            : Key(id: "page", title: layer == 1 ? "#+=" : "123", label: "Đổi trang ký hiệu", weight: 1.5, color: Self.function, size: 13)
        let first = addRow(letterKeys(letters[0]))
        let middle = letterKeys(letters[1])
        let halfKey = Key(id: "", title: "", weight: 0.5)
        let second = addRow(emojiOpen || layer == 1 ? middle : [halfKey] + middle + [halfKey])
        let third = addRow((emojiOpen ? [] : [modifier]) + letterKeys(letters[2]) + [
            Key(id: "delete", title: "⌫", label: "Xóa", weight: emojiOpen ? 1 : 1.5, color: Self.function)
        ])
        var bottom = emojiOpen
            ? [Key(id: "emoji", title: layer == 0 ? "ABC" : "123", label: "Đóng emoji", weight: 1.15, color: Self.function, size: 14)]
            : [Key(id: "mode", title: layer == 0 ? "123" : "ABC", label: "Chuyển chữ và số", weight: 1.15, color: Self.function, size: 14)]
        if emojiAllowed && !emojiOpen {
            bottom.append(Key(id: "emoji", title: "", label: "Mở emoji", color: Self.function))
        }
        if shownGlobe {
            bottom.append(Key(id: "globe", title: "", label: "Đổi bàn phím hệ thống", weight: 0.85, color: Self.function, size: 19))
        }
        let newline = enterLabel == "↵"
        bottom += [
            Key(id: ",", title: ",", label: "Dấu phẩy", weight: 0.9, size: 17),
            Key(id: "space", title: "dấu cách", label: "Dấu cách", weight: emojiAllowed && !emojiOpen ? 3.1 : 3.5, size: 13),
            Key(id: ".", title: ".", label: "Dấu chấm", weight: 0.9, size: 17),
            Key(id: "enter", title: enterLabel, label: newline ? "Xuống dòng" : enterLabel,
                weight: 1.45, color: newline ? Self.function : Self.rose, size: newline ? 21 : 14)
        ]
        let fourth = addRow(bottom)
        NSLayoutConstraint.activate([second, third, fourth].map { $0.heightAnchor.constraint(equalTo: first.heightAnchor) })
        reflectShift()
        reflectLanguage()
    }

    @discardableResult
    private func addRow(_ keys: [Key]) -> UIStackView {
        let row = UIStackView()
        row.axis = .horizontal
        row.alignment = .fill
        row.spacing = 0
        stack.addArrangedSubview(row)
        var anchor: (NSLayoutDimension, CGFloat)?
        for key in keys {
            let button = KeyButton(frame: .zero)
            button.setTitle(key.title, for: .normal)
            if key.id == "emoji", !emojiOpen {
                button.setImage(UIImage(systemName: "face.smiling", withConfiguration: UIImage.SymbolConfiguration(pointSize: 19)), for: .normal)
                button.tintColor = Self.ink
            }
            button.setTitleColor(key.id == "enter" && enterLabel != "↵" ? .white : Self.ink, for: .normal)
            button.titleLabel?.font = .systemFont(ofSize: key.size, weight: key.size < 18 ? .medium : .regular)
            button.titleLabel?.adjustsFontSizeToFitWidth = true
            button.titleLabel?.minimumScaleFactor = 0.65
            button.accessibilityLabel = key.label ?? key.title
            button.fill = key.color
            if key.id == "shift" { shiftButton = button }
            if layer == 0, key.id.count == 1, key.id.first?.isLetter == true {
                letterButtons.append((button, key.id))
            }
            let rowItem: UIView = key.id.isEmpty ? UIView() : button
            row.addArrangedSubview(rowItem)
            if let anchor {
                rowItem.widthAnchor.constraint(equalTo: anchor.0, multiplier: key.weight / anchor.1).isActive = true
            } else {
                anchor = (rowItem.widthAnchor, key.weight)
            }
            if key.id == "globe" {
                button.setImage(UIImage(systemName: "globe"), for: .normal)
                button.tintColor = Self.ink
                button.addTarget(self, action: #selector(handleInputModeList(from:with:)), for: .allTouchEvents)
                button.accessibleAction = { [weak self] in self?.advanceToNextInputMode() }
                button.addAction(UIAction { [weak self, weak button] _ in
                    if let button { self?.animate(button) }
                }, for: .touchDown)
            } else if key.id == "delete" {
                button.touchInset.left = 5
                button.addTarget(self, action: #selector(beginDelete(_:)), for: .touchDown)
                button.addTarget(self, action: #selector(finishDelete(_:)), for: .touchUpInside)
                button.addTarget(self, action: #selector(stopDelete), for: [.touchCancel, .touchUpOutside, .touchDragExit])
                button.accessibleAction = { [weak self, weak button] in
                    guard let self, let button else { return }
                    self.deleteOnce(button)
                }
            } else if !key.id.isEmpty {
                if key.id == "shift" || key.id == "page" { button.touchInset.right = 5 }
                if key.id == "enter" { button.touchInset = UIEdgeInsets(top: 3, left: 5, bottom: 0, right: 0) }
                button.addAction(UIAction { [weak self, weak button] _ in
                    if let button { self?.press(key.id, button: button) }
                }, for: .touchUpInside)
            }
        }
        return row
    }

    private func animate(_ button: UIButton, key: String = "") {
        mascot.hit(button.convert(CGPoint(x: button.bounds.midX, y: button.bounds.midY), to: mascot), key: key)
    }

    @objc private func beginDelete(_ button: UIButton) {
        stopDelete()
        deleteButton = button
        let timer = Timer(timeInterval: 0.38, repeats: false) { [weak self] _ in self?.startRepeating() }
        deleteTimer = timer
        RunLoop.main.add(timer, forMode: .common)
    }

    @objc private func finishDelete(_ button: UIButton) {
        let shouldDelete = deleteButton === button && !deleteRepeated
        stopDelete()
        if shouldDelete { deleteOnce(button) }
    }

    private func deleteOnce(_ button: UIButton) {
        playKeyFeedback()
        animate(button, key: "delete")
        textDocumentProxy.deleteBackward()
    }

    private func startRepeating() {
        guard let button = deleteButton else { return }
        deleteRepeated = true
        deleteOnce(button)
        let timer = Timer(timeInterval: 0.065, repeats: true) { [weak self] _ in
            guard let self, self.deleteButton != nil else { return }
            self.textDocumentProxy.deleteBackward()
        }
        deleteTimer = timer
        RunLoop.main.add(timer, forMode: .common)
    }

    @objc private func stopDelete() {
        deleteTimer?.invalidate()
        deleteTimer = nil
        deleteButton = nil
        deleteRepeated = false
    }

    private func playKeyFeedback() {
        UIDevice.current.playInputClick()
        keyFeedback.impactOccurred(intensity: 0.3)
    }

    private func press(_ id: String, button: UIButton) {
        playKeyFeedback()
        animate(button, key: id)
        switch id {
        case "mode": layer = layer == 0 ? 1 : 0
        case "page": layer = layer == 1 ? 2 : 1
        case "emoji": emojiOpen.toggle()
        case "shift":
            let now = CACurrentMediaTime()
            capsLock = !capsLock && shifted && lastShift >= 0 && now - lastShift < 0.3
            shifted = capsLock || !shifted
            lastShift = now
            reflectShift()
            return
        case "space": textDocumentProxy.insertText(" "); return
        case "enter": textDocumentProxy.insertText("\n"); return
        default:
            if emojiOpen {
                textDocumentProxy.insertText(id)
                return
            }
            let value = shifted && layer == 0 ? id.uppercased() : id
            insertLetter(value)
            guard shifted && !capsLock else { return }
            shifted = false
            reflectShift()
            return
        }
        rebuild()
    }

    private func insertLetter(_ value: String) {
        let proxy = textDocumentProxy
        let type = proxy.keyboardType ?? .default
        guard vietnamese, layer == 0, value.first?.isLetter == true,
              ![UIKeyboardType.emailAddress, .URL, .webSearch, .asciiCapable].contains(type),
              proxy.selectedText?.isEmpty != false,
              proxy.documentContextAfterInput?.first.map(Self.continuesWord) != true else {
            proxy.insertText(value)
            return
        }
        let context = String((proxy.documentContextBeforeInput ?? "").suffix(64))
        let edit = Telex.apply(context: context, key: value)
        for _ in 0..<edit.delete { proxy.deleteBackward() }
        if !edit.insert.isEmpty { proxy.insertText(edit.insert) }
    }

    private static func continuesWord(_ value: Character) -> Bool {
        if value.isLetter { return true }
        return value.unicodeScalars.contains {
            switch $0.properties.generalCategory {
            case .nonspacingMark, .spacingMark, .enclosingMark: return true
            default: return false
            }
        }
    }
}
