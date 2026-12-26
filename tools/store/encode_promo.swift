import Foundation
import AVFoundation
import CoreVideo
import CoreMedia

// Hardware-accelerated macOS AVFoundation H.264 1080p MP4 encoder + real soundtrack muxer.
// Reads raw RGBA8888 frames (bottom-up OpenGL order, flipped vertically on ingest) from stdin.

struct Config {
    var width = 1920
    var height = 1080
    var fps: Int32 = 30
    var outputPath = "store_assets/lorenzo_promo_1080p.mp4"
    var audioIntro = "android/assets/data/a_little_faith.mp3"
    var audioMain = "android/assets/data/baltic_levity.mp3"
    var audioFinale = "android/assets/data/music_japan.mp3"
    var introSec: Double = 5.0
    var mainEndSec: Double = 25.0
}

func parseArgs() -> Config {
    var cfg = Config()
    let args = CommandLine.arguments
    var i = 1
    while i < args.count {
        switch args[i] {
        case "--width": i += 1; cfg.width = Int(args[i]) ?? cfg.width
        case "--height": i += 1; cfg.height = Int(args[i]) ?? cfg.height
        case "--fps": i += 1; cfg.fps = Int32(args[i]) ?? cfg.fps
        case "--out": i += 1; cfg.outputPath = args[i]
        case "--audio-intro": i += 1; cfg.audioIntro = args[i]
        case "--audio-main": i += 1; cfg.audioMain = args[i]
        case "--audio-finale": i += 1; cfg.audioFinale = args[i]
        case "--intro-sec": i += 1; cfg.introSec = Double(args[i]) ?? cfg.introSec
        case "--main-end-sec": i += 1; cfg.mainEndSec = Double(args[i]) ?? cfg.mainEndSec
        default: break
        }
        i += 1
    }
    return cfg
}

func readExact(fd: Int32, buffer: UnsafeMutableRawPointer, count: Int) -> Bool {
    var offset = 0
    while offset < count {
        let n = read(fd, buffer.advanced(by: offset), count - offset)
        if n < 0 {
            if errno == EINTR { continue }
            return false
        }
        if n == 0 {
            return false
        }
        offset += n
    }
    return true
}

func run() throws {
    let cfg = parseArgs()
    let outURL = URL(fileURLWithPath: cfg.outputPath)
    let outDir = outURL.deletingLastPathComponent()
    try FileManager.default.createDirectory(at: outDir, withIntermediateDirectories: true)

    let tempVideoURL = outDir.appendingPathComponent(".tmp_video_only.mp4")
    try? FileManager.default.removeItem(at: tempVideoURL)
    try? FileManager.default.removeItem(at: outURL)

    let writer = try AVAssetWriter(outputURL: tempVideoURL, fileType: .mp4)
    let videoSettings: [String: Any] = [
        AVVideoCodecKey: AVVideoCodecType.h264,
        AVVideoWidthKey: cfg.width,
        AVVideoHeightKey: cfg.height,
        AVVideoCompressionPropertiesKey: [
            AVVideoAverageBitRateKey: 10_000_000,
            AVVideoProfileLevelKey: AVVideoProfileLevelH264HighAutoLevel,
            AVVideoMaxKeyFrameIntervalKey: Int(cfg.fps * 2)
        ]
    ]
    let videoInput = AVAssetWriterInput(mediaType: .video, outputSettings: videoSettings)
    videoInput.expectsMediaDataInRealTime = false

    let sourceAttrs: [String: Any] = [
        kCVPixelBufferPixelFormatTypeKey as String: Int(kCVPixelFormatType_32BGRA),
        kCVPixelBufferWidthKey as String: cfg.width,
        kCVPixelBufferHeightKey as String: cfg.height
    ]
    let adaptor = AVAssetWriterInputPixelBufferAdaptor(
        assetWriterInput: videoInput,
        sourcePixelBufferAttributes: sourceAttrs
    )

    guard writer.canAdd(videoInput) else {
        throw NSError(domain: "EncodePromo", code: 1, userInfo: [NSLocalizedDescriptionKey: "Cannot add video input"])
    }
    writer.add(videoInput)
    writer.startWriting()
    writer.startSession(atSourceTime: .zero)

    let rowBytes = cfg.width * 4
    let frameBytes = rowBytes * cfg.height
    let rawBuf = UnsafeMutablePointer<UInt8>.allocate(capacity: frameBytes)
    defer { rawBuf.deallocate() }

    var frameCount: Int64 = 0
    while readExact(fd: STDIN_FILENO, buffer: rawBuf, count: frameBytes) {
        while !videoInput.isReadyForMoreMediaData {
            usleep(2000)
        }
        guard let pool = adaptor.pixelBufferPool else {
            throw NSError(domain: "EncodePromo", code: 2, userInfo: [NSLocalizedDescriptionKey: "Missing pixelBufferPool"])
        }
        var maybePB: CVPixelBuffer?
        let status = CVPixelBufferPoolCreatePixelBuffer(nil, pool, &maybePB)
        guard status == kCVReturnSuccess, let pb = maybePB else {
            throw NSError(domain: "EncodePromo", code: 3, userInfo: [NSLocalizedDescriptionKey: "Failed to allocate CVPixelBuffer"])
        }

        CVPixelBufferLockBaseAddress(pb, [])
        if let dstBase = CVPixelBufferGetBaseAddress(pb)?.assumingMemoryBound(to: UInt8.self) {
            let dstStride = CVPixelBufferGetBytesPerRow(pb)
            // Input is bottom-up OpenGL RGBA; convert to top-down BGRA
            for y in 0..<cfg.height {
                let srcRow = rawBuf.advanced(by: (cfg.height - 1 - y) * rowBytes)
                let dstRow = dstBase.advanced(by: y * dstStride)
                var x = 0
                while x < rowBytes {
                    dstRow[x]     = srcRow[x + 2] // B
                    dstRow[x + 1] = srcRow[x + 1] // G
                    dstRow[x + 2] = srcRow[x]     // R
                    dstRow[x + 3] = 255           // A
                    x += 4
                }
            }
        }
        CVPixelBufferUnlockBaseAddress(pb, [])

        let pts = CMTime(value: frameCount, timescale: cfg.fps)
        if !adaptor.append(pb, withPresentationTime: pts) {
            throw writer.error ?? NSError(domain: "EncodePromo", code: 4, userInfo: [NSLocalizedDescriptionKey: "Append failed"])
        }
        frameCount += 1
    }

    videoInput.markAsFinished()
    let writeSem = DispatchSemaphore(value: 0)
    writer.finishWriting {
        writeSem.signal()
    }
    writeSem.wait()

    if writer.status != .completed {
        throw writer.error ?? NSError(domain: "EncodePromo", code: 5, userInfo: [NSLocalizedDescriptionKey: "Writer failed"])
    }

    let totalDurationSec = Double(frameCount) / Double(cfg.fps)
    fputs("Encoded \(frameCount) video frames (\(String(format: "%.2f", totalDurationSec))s)\n", stderr)

    // Mux real game soundtrack with smooth crossfades + ending fade-out
    let comp = AVMutableComposition()
    let videoAsset = AVURLAsset(url: tempVideoURL)
    guard let srcVideoTrack = videoAsset.tracks(withMediaType: .video).first,
          let compVideoTrack = comp.addMutableTrack(withMediaType: .video, preferredTrackID: kCMPersistentTrackID_Invalid) else {
        throw NSError(domain: "EncodePromo", code: 6, userInfo: [NSLocalizedDescriptionKey: "Could not read video track"])
    }
    let totalTime = CMTime(seconds: totalDurationSec, preferredTimescale: 600)
    try compVideoTrack.insertTimeRange(CMTimeRange(start: .zero, duration: totalTime), of: srcVideoTrack, at: .zero)

    var audioMixParams: [AVMutableAudioMixInputParameters] = []
    let xfade: Double = 0.8

    func addMusicSegment(path: String, atStart: Double, duration: Double, srcOffset: Double, fadeIn: Double, fadeOut: Double, peakVol: Float) {
        guard FileManager.default.fileExists(atPath: path), duration > 0.1 else { return }
        let asset = AVURLAsset(url: URL(fileURLWithPath: path))
        guard let track = asset.tracks(withMediaType: .audio).first,
              let compAudio = comp.addMutableTrack(withMediaType: .audio, preferredTrackID: kCMPersistentTrackID_Invalid) else {
            return
        }
        let assetDur = CMTimeGetSeconds(asset.duration)
        let startSrc = min(srcOffset, max(0.0, assetDur - 1.0))
        let avail = max(0.1, assetDur - startSrc)
        let segDur = min(duration, avail)
        let srcRange = CMTimeRange(start: CMTime(seconds: startSrc, preferredTimescale: 600),
                                   duration: CMTime(seconds: segDur, preferredTimescale: 600))
        let insertAt = CMTime(seconds: atStart, preferredTimescale: 600)
        do {
            try compAudio.insertTimeRange(srcRange, of: track, at: insertAt)
            let params = AVMutableAudioMixInputParameters(track: compAudio)
            params.setVolume(peakVol, at: insertAt)
            if fadeIn > 0.01 {
                params.setVolumeRamp(fromStartVolume: 0.0, toEndVolume: peakVol,
                                     timeRange: CMTimeRange(start: insertAt, duration: CMTime(seconds: fadeIn, preferredTimescale: 600)))
            }
            if fadeOut > 0.01 {
                let foStart = CMTime(seconds: atStart + max(0.0, segDur - fadeOut), preferredTimescale: 600)
                params.setVolumeRamp(fromStartVolume: peakVol, toEndVolume: 0.0,
                                     timeRange: CMTimeRange(start: foStart, duration: CMTime(seconds: fadeOut, preferredTimescale: 600)))
            }
            audioMixParams.append(params)
        } catch {
            fputs("Warning: failed to insert audio \(path): \(error)\n", stderr)
        }
    }

    let introDur = min(cfg.introSec + xfade, totalDurationSec)
    addMusicSegment(path: cfg.audioIntro, atStart: 0.0, duration: introDur, srcOffset: 0.5, fadeIn: 0.35, fadeOut: xfade, peakVol: 0.85)

    let mainStart = max(0.0, cfg.introSec - 0.1)
    let mainDur = max(0.0, min(cfg.mainEndSec + xfade, totalDurationSec) - mainStart)
    addMusicSegment(path: cfg.audioMain, atStart: mainStart, duration: mainDur, srcOffset: 0.0, fadeIn: xfade, fadeOut: xfade, peakVol: 0.90)

    let finStart = max(0.0, cfg.mainEndSec - 0.1)
    let finDur = max(0.0, totalDurationSec - finStart)
    addMusicSegment(path: cfg.audioFinale, atStart: finStart, duration: finDur, srcOffset: 2.0, fadeIn: xfade, fadeOut: 1.4, peakVol: 0.90)

    guard let exporter = AVAssetExportSession(asset: comp, presetName: AVAssetExportPreset1920x1080) else {
        throw NSError(domain: "EncodePromo", code: 7, userInfo: [NSLocalizedDescriptionKey: "Failed to create exporter"])
    }
    exporter.outputURL = outURL
    exporter.outputFileType = .mp4
    exporter.shouldOptimizeForNetworkUse = true
    if !audioMixParams.isEmpty {
        let mix = AVMutableAudioMix()
        mix.inputParameters = audioMixParams
        exporter.audioMix = mix
    }

    let expSem = DispatchSemaphore(value: 0)
    exporter.exportAsynchronously {
        expSem.signal()
    }
    expSem.wait()

    try? FileManager.default.removeItem(at: tempVideoURL)

    if exporter.status != .completed {
        throw exporter.error ?? NSError(domain: "EncodePromo", code: 8, userInfo: [NSLocalizedDescriptionKey: "Export failed: \(exporter.status.rawValue)"])
    }
    fputs("Wrote final promo video: \(cfg.outputPath)\n", stderr)
}

do {
    try run()
} catch {
    fputs("ERROR: \(error)\n", stderr)
    exit(1)
}
