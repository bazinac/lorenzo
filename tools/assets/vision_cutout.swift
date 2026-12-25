import Foundation
import Vision
import CoreImage
import AppKit
import ImageIO
import UniformTypeIdentifiers

// Usage:
//   vision_cutout <input_image> <output_rgba_png> [--largest]
//
// Uses macOS Vision VNGenerateForegroundInstanceMaskRequest to lift foreground
// food objects onto a full-alpha transparent RGBA PNG.

let args = CommandLine.arguments
guard args.count >= 3 else {
    fputs("Usage: vision_cutout <input_image> <output_rgba_png> [--largest]\n", stderr)
    exit(2)
}

let inputPath = args[1]
let outputPath = args[2]
let largestOnly = args.contains("--largest")

let inputURL = URL(fileURLWithPath: inputPath)
guard let ciImage = CIImage(contentsOf: inputURL, options: [.applyOrientationProperty: true]) else {
    fputs("ERROR: Could not load input image: \(inputPath)\n", stderr)
    exit(1)
}

if #available(macOS 14.0, *) {
    let request = VNGenerateForegroundInstanceMaskRequest()
    let handler = VNImageRequestHandler(ciImage: ciImage, options: [:])
    do {
        try handler.perform([request])
    } catch {
        fputs("ERROR: Vision request failed: \(error.localizedDescription)\n", stderr)
        exit(1)
    }

    guard let result = request.results?.first as? VNInstanceMaskObservation else {
        fputs("ERROR: No foreground instance mask returned for \(inputPath)\n", stderr)
        exit(3)
    }

    let allInstances = result.allInstances
    if allInstances.isEmpty {
        fputs("ERROR: Empty foreground instance mask for \(inputPath)\n", stderr)
        exit(3)
    }

    var selectedInstances = allInstances
    if largestOnly && allInstances.count > 1 {
        // Compute rough area of each instance using its generated mask
        var bestInstance: Int = allInstances.first!
        var bestCount: Int = -1
        for idx in allInstances {
            if let buf = try? result.generateMask(forInstances: IndexSet(integer: idx)) {
                CVPixelBufferLockBaseAddress(buf, .readOnly)
                let w = CVPixelBufferGetWidth(buf)
                let h = CVPixelBufferGetHeight(buf)
                let bpr = CVPixelBufferGetBytesPerRow(buf)
                var count = 0
                if let base = CVPixelBufferGetBaseAddress(buf) {
                    let ptr = base.assumingMemoryBound(to: UInt8.self)
                    let step = max(1, min(w, h) / 128)
                    var y = 0
                    while y < h {
                        let row = ptr + y * bpr
                        var x = 0
                        while x < w {
                            if row[x] > 127 { count += 1 }
                            x += step
                        }
                        y += step
                    }
                }
                CVPixelBufferUnlockBaseAddress(buf, .readOnly)
                if count > bestCount {
                    bestCount = count
                    bestInstance = idx
                }
            }
        }
        selectedInstances = IndexSet(integer: bestInstance)
    }

    do {
        let maskedBuffer = try result.generateMaskedImage(
            ofInstances: selectedInstances,
            from: handler,
            croppedToInstancesExtent: true
        )
        let outCI = CIImage(cvPixelBuffer: maskedBuffer)
        let context = CIContext(options: [.useSoftwareRenderer: false])
        guard let cgImage = context.createCGImage(outCI, from: outCI.extent, format: .RGBA8, colorSpace: CGColorSpaceCreateDeviceRGB()) else {
            fputs("ERROR: Failed to render CGImage for \(inputPath)\n", stderr)
            exit(1)
        }

        let outURL = URL(fileURLWithPath: outputPath)
        try FileManager.default.createDirectory(at: outURL.deletingLastPathComponent(), withIntermediateDirectories: true)
        guard let dest = CGImageDestinationCreateWithURL(outURL as CFURL, UTType.png.identifier as CFString, 1, nil) else {
            fputs("ERROR: Failed to create PNG destination: \(outputPath)\n", stderr)
            exit(1)
        }
        CGImageDestinationAddImage(dest, cgImage, nil)
        guard CGImageDestinationFinalize(dest) else {
            fputs("ERROR: Failed to finalize PNG: \(outputPath)\n", stderr)
            exit(1)
        }
        print("OK \(cgImage.width)x\(cgImage.height) instances=\(selectedInstances.count)/\(allInstances.count) -> \(outputPath)")
    } catch {
        fputs("ERROR: Mask generation failed: \(error.localizedDescription)\n", stderr)
        exit(1)
    }
} else {
    fputs("ERROR: macOS 14+ required for VNGenerateForegroundInstanceMaskRequest\n", stderr)
    exit(4)
}
