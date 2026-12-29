# PDFPilot

**Every PDF Task. One Powerful Tool.**

PDFPilot is an offline Android PDF toolkit by **Moz Kingdom**. It is designed for people who want common PDF operations on their phone without uploading private documents to a website.

- Developer team: **Moz Kingdom**
- Support and feedback: **mozkingdom@gmail.com**
- Current release prepared for publication: **1.0.2** (`versionCode 3`)
- Package: `com.pdfpilot.app`
- APK size: **12,473,738 bytes**
- APK SHA-256: `0aa0a8247544023d23ab25a1cb2d66010c78f6219deb71c449f379c1dfd8852d`

> The images in this repository are labelled **UI renders**, not screenshots captured on a physical phone.

## UI renders

| Persian, light | English, light |
| --- | --- |
| ![PDFPilot Persian tools UI render](screenshots/fa-light-tools-1.0.2-render.png) | ![PDFPilot English tools UI render](screenshots/en-light-tools-1.0.2-render.png) |

| Persian, dark | English, dark |
| --- | --- |
| ![PDFPilot Persian dark tools UI render](screenshots/fa-dark-tools-1.0.2-render.png) | ![PDFPilot English dark tools UI render](screenshots/en-dark-tools-1.0.2-render.png) |

![PDFPilot Persian About UI render](screenshots/fa-about-1.0.2-render.png)

## Features

PDFPilot 1.0.2 includes 16 tools:

- Merge multiple PDFs, including password-protected inputs when the correct passwords are provided
- Split or extract pages and page ranges
- Compress PDFs and report the resulting size
- Convert JPG, PNG, and WebP images to PDF
- Convert typed or pasted text to PDF
- Scan pages with the system camera or gallery and create a PDF
- Organize pages: reorder, delete, and duplicate
- Rotate pages permanently
- Add text or image watermarks
- Add page numbers
- Protect a PDF with an opening password using AES-128 or AES-256
- Remove password protection when the user knows the correct password and is authorized to open the document
- Add a visual signature and text annotation
- Extract and search text from text-based PDFs
- Run offline Persian and English OCR with Tesseract
- View and edit supported PDF metadata

The app also includes a PDF viewer, recent documents, favorites, operation history, search, light and dark themes, and sharing/printing through Android.

Original files are not intentionally modified by PDF operations. Outputs are written separately and checked before success is reported.

## Languages

The complete, enabled interface languages in version 1.0.2 are:

- English
- Persian, with RTL layout

Other languages are present only as incomplete registry entries. They are hidden from language selection and are **not** claimed as supported until translation and layout QA are complete.

OCR language data included in the APK is Persian (`fas`) and English (`eng`). OCR can contain recognition errors and results should be reviewed before use.

## Privacy

- PDF processing is performed on the device.
- No account is required.
- The APK declares **no Android permissions**.
- There is no `INTERNET` permission and no document upload.
- There are no analytics or advertising SDKs in the prepared 1.0.2 build.
- History stores file names and operation types, not document content or passwords.
- Sharing, exporting, and printing happen only when the user chooses those actions.

The scanner uses the system camera application or gallery picker, so PDFPilot itself does not request the Android `CAMERA` permission.

## Compatibility

- `minSdk 21` (Android 5.0)
- `targetSdk 35`
- `compileSdk 35`
- Native OCR libraries for `armeabi-v7a` (ARM 32-bit) and `arm64-v8a` (ARM 64-bit)
- Android 9 / API 28 is within the supported SDK range

Important: version 1.0.2 has passed host-side tests and APK inspection, but a final physical-device test on a Galaxy A10s running Android 9 is still required before it should be described as fully device-verified. Camera scanning, real-scan OCR accuracy, printing/sharing, and image-heavy compression also need physical-device confirmation.

## Installation

Download `pdfpilot-1.0.2-release.apk` from the GitHub release when it is published, then open it on the Android device and allow installation from the browser or file manager if Android asks.

Before installing, the SHA-256 checksum above can be used to verify that the downloaded file is the prepared 1.0.2 release APK.

## Testing

The 1.0.2 QA cycle reports **50 host-side checks passed and 0 failed**, covering PDF operations and supporting logic such as:

- Merge, including encrypted input
- Split, extraction, invalid and reversed ranges
- Page organization and rotation
- Watermarks and page numbers
- Images-to-PDF and text-to-PDF
- Visual signature placement
- Text extraction and search
- Metadata round-trip
- AES-128 and AES-256 protection, wrong-password rejection, and authorized unlocking
- Structural compression
- Corrupt and empty input handling
- A PDF with more than 50 pages
- Original-file preservation by SHA-256
- Cancellation and split-output overwrite protection
- Share path guarding
- Persian/RTL and English/LTR strings and labels

These are host tests, not a substitute for physical-device testing.

## Known limitations

- **DOCX and HTML conversion are not included.** PDFPilot does not show fake conversion buttons for formats it cannot process reliably offline.
- **The signature is visual only.** It is not a cryptographic or legally certified digital signature.
- **Persian text inside generated PDF content is limited.** The interface is fully Persian, but watermark and text-to-PDF content use standard PDF fonts that cannot correctly shape all Persian text.
- **Automatic document-edge detection is not claimed.** Scanning uses camera/gallery pages and the available in-app adjustments.
- **OCR is not perfect.** Persian and English OCR run offline, but recognition errors are possible, especially on low-quality scans.
- **Only English and Persian are complete interface languages** in 1.0.2.
- **Physical-device verification is pending** for the Galaxy A10s/Android 9 target and for camera, real-scan OCR, print/share, and image-heavy compression.

## Building from source

The prepared source uses a manual Android build pipeline rather than Gradle.

Requirements:

- JDK 17
- Android SDK platform 35
- Android build-tools 35.0.0

Build a debug-signed APK:

```bash
./build.sh
```

Build a release APK with your own keystore:

```bash
RELEASE_KEYSTORE=/path/to/keystore \
RELEASE_KS_PASS_FILE=/path/to/password-file \
./build.sh
```

Never commit a release keystore or its password to the repository.

Vendored dependencies are in `app/libs/`. Persian and English Tesseract data are in `app/src/main/assets/tessdata/`.

## Third-party licenses

PDFPilot uses PDFBox-Android, Bouncy Castle, Tesseract4Android/Tesseract, Leptonica, and tessdata. Full third-party license texts are included in [`THIRD_PARTY_LICENSES.md`](THIRD_PARTY_LICENSES.md) and in the app's About section.

No open-source license for PDFPilot's own source code has been selected yet. Publishing the source in a public repository does not by itself grant reuse rights beyond those provided by the applicable third-party licenses.

## Support

Questions, bug reports, and feedback:

**mozkingdom@gmail.com**

Created by **Moz Kingdom**.
