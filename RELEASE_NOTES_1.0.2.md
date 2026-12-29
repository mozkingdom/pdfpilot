# PDFPilot 1.0.2

PDFPilot 1.0.2 is an offline Android PDF toolkit by **Moz Kingdom**.

## Download

- File: `pdfpilot-1.0.2-release.apk`
- Version: `1.0.2` (`versionCode 3`)
- Size: `12,473,738` bytes
- SHA-256: `0aa0a8247544023d23ab25a1cb2d66010c78f6219deb71c449f379c1dfd8852d`
- Package: `com.pdfpilot.app`

## Highlights

- 16 PDF tools: merge, split/extract, compress, images-to-PDF, text-to-PDF, scan-to-PDF, organize, rotate, watermark, page numbers, protect, authorized unlock, visual signature/annotation, text extraction/search, Persian/English OCR, and metadata
- Complete English and Persian interface, including RTL layout
- Light and dark themes
- Offline processing with no account and no document uploads
- No Android permissions declared; no `INTERNET` permission
- ARM 32-bit (`armeabi-v7a`) and ARM 64-bit (`arm64-v8a`) native OCR libraries
- `minSdk 21`, `targetSdk 35`, `compileSdk 35`

## Fixes in the 1.0.2 QA cycle

- Distinct vector icons and colors for all 16 tools
- Only the active bottom-navigation tab is highlighted
- Corrected Persian merge label to «ادغام فایل‌های PDF»
- Serialized PDF rendering to reduce multithreading crash risk
- Printing an encrypted PDF now uses a decrypted copy after authorization
- Text search loads the document once instead of reopening it for every page
- Merge asks for passwords for encrypted inputs
- Split outputs use unique names and all outputs are recorded
- Reversed page ranges now produce a clear error
- Very long words are wrapped in text-to-PDF
- Watermark font size is limited to a valid range
- The app warns when an output created from an encrypted input is not password-protected
- Input copying checks available storage and applies a 500 MB limit
- Removed the unnecessary `CAMERA` permission; scanning uses the system camera/gallery

## Testing

50 host-side checks passed and 0 failed. These tests cover core PDF operations, encrypted files, corrupt/empty inputs, a large PDF, original-file preservation, cancellation, path guarding, and English/Persian UI strings.

Physical-device testing on Galaxy A10s/Android 9, camera scanning, real-scan OCR, print/share, and image-heavy compression is still pending and should be completed before describing this release as fully device-verified.

## Known limitations

- DOCX and HTML conversion are not included.
- The signature is visual only, not cryptographic or legally certified.
- Persian text inside generated PDF content is limited by standard PDF fonts; the Persian interface itself is complete.
- Only English and Persian are complete interface languages. Other registry languages are incomplete and hidden.
- OCR results may contain errors and should be reviewed.

## Support

Developer team: **Moz Kingdom**  
Support and feedback: **mozkingdom@gmail.com**
