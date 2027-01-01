import UIKit

private extension UIColor {
    convenience init(rgb value: UInt32) {
        self.init(red: CGFloat((value >> 16) & 255) / 255,
                  green: CGFloat((value >> 8) & 255) / 255,
                  blue: CGFloat(value & 255) / 255, alpha: 1)
    }
}

enum Mascot: String {
    case cat, rabbit, panda, frog

    var label: String {
        switch self {
        case .cat: return "Mèo đen"
        case .rabbit: return "Thỏ Kem"
        case .panda: return "Gấu Trúc"
        case .frog: return "Ếch Matcha"
        }
    }

    var next: Self {
        switch self {
        case .cat: return .rabbit
        case .rabbit: return .panda
        case .panda: return .frog
        case .frog: return .cat
        }
    }

    var colors: (outline: UIColor, body: UIColor, stamp: UIColor) {
        let values: (UInt32, UInt32, UInt32)
        switch self {
        case .cat: values = (0x20212B, 0x20212B, 0x5B2742)
        case .rabbit: values = (0x704C58, 0xFFF3E0, 0xB46A83)
        case .panda: values = (0x282B35, 0xF8F6EF, 0x454758)
        case .frog: values = (0x3B6652, 0xACD77D, 0x558361)
        }
        return (UIColor(rgb: values.0), UIColor(rgb: values.1), UIColor(rgb: values.2))
    }
}

final class CatOverlay: UIView {
    private struct Reach {
        let target: CGPoint
        let start: CFTimeInterval
        let travel: CFTimeInterval
    }

    private struct Stamp {
        let point: CGPoint
        let start: CFTimeInterval
    }

    var mascot = Mascot.cat {
        didSet {
            guard mascot != oldValue else { return }
            colors = mascot.colors
            resetAnimation()
        }
    }
    private var colors = Mascot.cat.colors
    private var reaches: [Reach?] = [nil, nil]
    private var stamps: [Stamp] = []
    private var link: CADisplayLink?
    private var powerObserver: NSObjectProtocol?
    private var lowPower = false
    private var fadingOnly = false
    private var blinkUntil = -1.0
    private var lastBlink = -3.9
    private var lastHit = -100.0
    private var lastPaw = 1
    var headHeight: CGFloat = 23

    override init(frame: CGRect) {
        super.init(frame: frame)
        backgroundColor = .clear
        isOpaque = false
        contentMode = .redraw
    }

    required init?(coder: NSCoder) { nil }

    func start() {
        stop()
        lowPower = ProcessInfo.processInfo.isLowPowerModeEnabled
        powerObserver = NotificationCenter.default.addObserver(
            forName: .NSProcessInfoPowerStateDidChange, object: nil, queue: .main
        ) { [weak self] _ in
            guard let self else { return }
            self.lowPower = ProcessInfo.processInfo.isLowPowerModeEnabled
            if self.lowPower { self.resetAnimation() }
        }
    }

    func stop() {
        if let powerObserver { NotificationCenter.default.removeObserver(powerObserver) }
        powerObserver = nil
        resetAnimation()
    }

    private func resetAnimation() {
        link?.invalidate()
        link = nil
        reaches = [nil, nil]
        stamps.removeAll(keepingCapacity: true)
        lastHit = -100
        blinkUntil = -1
        setNeedsDisplay()
    }

    func hit(_ target: CGPoint) {
        guard !lowPower, !UIAccessibility.isReduceMotionEnabled else {
            if lastHit >= 0 { resetAnimation() }
            return
        }
        let now = CACurrentMediaTime()
        let preferred = target.x < bounds.width * 0.79 ? 0 : 1
        let paw = now - (reaches[preferred]?.start ?? -100) < 0.155 ? 1 - lastPaw : preferred
        let travel = now - lastHit < 0.11 ? 0.043 : 0.077
        lastHit = now
        lastPaw = paw
        reaches[paw] = Reach(target: target, start: now, travel: travel)
        if now - lastBlink >= 3.9 {
            lastBlink = now
            blinkUntil = now + 0.125
        }
        if stamps.count >= 12 { stamps.removeFirst() }
        stamps.append(Stamp(point: target, start: now + travel))
        activateLink()
        setFadingOnly(false)
    }

    private func activateLink() {
        guard link == nil else { return }
        let displayLink = CADisplayLink(target: self, selector: #selector(tick))
        displayLink.preferredFrameRateRange = CAFrameRateRange(minimum: 30, maximum: 60, preferred: 60)
        fadingOnly = false
        displayLink.add(to: .main, forMode: .common)
        link = displayLink
    }

    private func setFadingOnly(_ fading: Bool) {
        guard fadingOnly != fading else { return }
        fadingOnly = fading
        let rate: Float = fading ? 30 : 60
        link?.preferredFrameRateRange = CAFrameRateRange(minimum: 30, maximum: rate, preferred: rate)
    }

    @objc private func tick() {
        let now = CACurrentMediaTime()
        stamps.removeAll { now - $0.start > 0.42 }
        setNeedsDisplay()
        if stamps.isEmpty, now - lastHit > 0.24 {
            link?.invalidate()
            link = nil
        } else {
            setFadingOnly(now - lastHit > 0.24)
        }
    }

    private func ellipse(_ context: CGContext, _ x: CGFloat, _ y: CGFloat,
                         _ width: CGFloat, _ height: CGFloat, _ color: UIColor) {
        context.setFillColor(color.cgColor)
        context.fillEllipse(in: CGRect(x: x - width / 2, y: y - height / 2, width: width, height: height))
    }

    private func line(_ context: CGContext, from start: CGPoint, to end: CGPoint, width: CGFloat, color: UIColor) {
        context.beginPath()
        context.setStrokeColor(color.cgColor)
        context.setLineWidth(width)
        context.setLineCap(.round)
        context.move(to: start)
        context.addQuadCurve(to: end, control: CGPoint(x: start.x + (end.x - start.x) * 0.25, y: end.y - 4))
        context.strokePath()
    }

    private func outlinedOval(_ context: CGContext, _ x: CGFloat, _ y: CGFloat, _ width: CGFloat, _ height: CGFloat) {
        ellipse(context, x, y, width + 2, height + 2, colors.outline)
        ellipse(context, x, y, width, height, colors.body)
    }

    override func draw(_ rect: CGRect) {
        guard let context = UIGraphicsGetCurrentContext() else { return }
        let now = CACurrentMediaTime()
        let center = bounds.width * 0.79
        let elapsed = now - lastHit
        let pulse = elapsed < 0.22 ? CGFloat(sin(.pi * elapsed / 0.22)) : 0
        let height = headHeight + (mascot == .rabbit ? 6 : 0) - (mascot == .frog ? 4 * pulse : 0)
        for stamp in stamps {
            let age = now - stamp.start
            guard age >= 0, age < 0.42 else { continue }
            let tint = colors.stamp.withAlphaComponent(CGFloat(0.45 * (1 - age / 0.42)))
            let point = stamp.point
            ellipse(context, point.x, point.y + 6, 9, 6, tint)
            for toe in -1...1 {
                ellipse(context, point.x + CGFloat(toe * 4), point.y + (toe == 0 ? 0 : 2), 3, 4, tint)
            }
        }
        for paw in 0...1 {
            let start = CGPoint(x: center + (paw == 0 ? -8 : 8), y: height + 8)
            let resting = CGPoint(x: start.x, y: start.y + 17)
            var end = resting
            if let reach = reaches[paw] {
                let age = now - reach.start
                let phase = age < reach.travel ? age / reach.travel : max(0, 1 - max(0, age - reach.travel - 0.022) / 0.124)
                let amount = CGFloat(sin(.pi / 2 * phase))
                end.x += (reach.target.x - resting.x) * amount
                end.y += (reach.target.y - resting.y) * amount
            }
            line(context, from: start, to: end, width: mascot == .panda ? 8 : 7, color: colors.outline)
            if mascot == .rabbit || mascot == .frog {
                line(context, from: start, to: end, width: 4, color: colors.body)
            }
        }

        context.saveGState()
        context.translateBy(x: center, y: height)
        if mascot == .rabbit {
            let scale: CGFloat = headHeight < 20 ? 0.64 : 0.79
            context.scaleBy(x: scale, y: scale)
        }
        let blink = now < blinkUntil
        let gaze: CGFloat = elapsed < 0.24 ? ((reaches[lastPaw]?.target.x ?? center) < center ? -1.4 : 1.4) : 0
        if mascot == .cat { drawCat(context, blink: blink, gaze: gaze) }
        else { drawAnimal(context, blink: blink, gaze: gaze, pulse: pulse) }
        context.restoreGState()
    }

    private func drawAnimal(_ context: CGContext, blink: Bool, gaze: CGFloat, pulse: CGFloat) {
        let sides: [CGFloat] = [-1, 1]
        switch mascot {
        case .rabbit:
            for side in sides {
                context.saveGState()
                context.translateBy(x: side * 9, y: -11)
                context.rotate(by: side * (0.15 + pulse * 0.14))
                outlinedOval(context, 0, -9, 10, 26)
                ellipse(context, 0, -9, 4.8, 17, UIColor(rgb: 0xECA5B3))
                context.restoreGState()
            }
            outlinedOval(context, 0, 1.5, 37, 28)
            for side in sides {
                ellipse(context, side * 7 + gaze * 0.45, 1, 3.6, blink ? 1.2 : 5.6, colors.outline)
                ellipse(context, side * 12, 7, 6, 3.1, UIColor(rgb: 0xF5B0B9))
            }
            ellipse(context, 0, 6, 4.2, 3.3, UIColor(rgb: 0xBD758A))
        case .panda:
            for side in sides { ellipse(context, side * 15, -11, 14, 14, colors.outline) }
            outlinedOval(context, 0, 1, 39, 30)
            for side in sides {
                ellipse(context, side * 8, 0, 12, 13, colors.outline)
                ellipse(context, side * 8 + gaze, -0.7, 5, blink ? 1.2 : 5.8, .white)
                if !blink { ellipse(context, side * 8 + gaze, 0.15, 2.3, 3.3, colors.outline) }
            }
            ellipse(context, 0, 6, 5, 3.8, colors.outline)
        case .frog:
            for side in sides { outlinedOval(context, side * 10, -7, 16, 17) }
            outlinedOval(context, 0, 3, 41, 24)
            for side in sides {
                ellipse(context, side * 10, -5, 10, blink ? 2 : 10, UIColor(rgb: 0xFFFBE9))
                if !blink { ellipse(context, side * 10 + gaze, -4.6, 4, 5.8, colors.outline) }
                ellipse(context, side * 13, 6, 6.6, 3.5, UIColor(rgb: 0xF1A69E))
            }
        case .cat:
            return
        }
        let mouth = UIBezierPath()
        mouth.move(to: CGPoint(x: -4, y: 9))
        mouth.addQuadCurve(to: CGPoint(x: 4, y: 9), controlPoint: CGPoint(x: 0, y: 13))
        mouth.lineWidth = 1.2
        mouth.lineCapStyle = .round
        colors.outline.setStroke()
        mouth.stroke()
    }

    private func drawCat(_ context: CGContext, blink: Bool, gaze: CGFloat) {
        let head = UIBezierPath()
        head.move(to: CGPoint(x: -19, y: 1))
        head.addLine(to: CGPoint(x: -16, y: -17))
        head.addQuadCurve(to: CGPoint(x: -12, y: -17), controlPoint: CGPoint(x: -15, y: -21))
        head.addLine(to: CGPoint(x: -5, y: -10))
        head.addQuadCurve(to: CGPoint(x: 6, y: -10), controlPoint: CGPoint(x: 0, y: -12))
        head.addLine(to: CGPoint(x: 14, y: -18))
        head.addQuadCurve(to: CGPoint(x: 17, y: -16), controlPoint: CGPoint(x: 17, y: -20))
        head.addLine(to: CGPoint(x: 20, y: 1))
        head.addCurve(to: CGPoint(x: -19, y: 1), controlPoint1: CGPoint(x: 24, y: 21),
                      controlPoint2: CGPoint(x: -23, y: 21))
        colors.outline.setFill()
        head.fill()
        for side: CGFloat in [-1, 1] {
            ellipse(context, side * 8, 2, 10, blink ? 1.6 : 7, .white)
            if !blink { ellipse(context, side * 8 + gaze, 2.4, 3, 5, colors.outline) }
            let whisker = UIColor(white: 0.49, alpha: 1)
            line(context, from: CGPoint(x: side * 11, y: 8), to: CGPoint(x: side * 22, y: 7), width: 1, color: whisker)
            line(context, from: CGPoint(x: side * 12, y: 10), to: CGPoint(x: side * 20, y: 11), width: 1, color: whisker)
        }
        ellipse(context, 0, 7, 4, 2.5, UIColor(red: 0.95, green: 0.63, blue: 0.75, alpha: 1))
    }
}
