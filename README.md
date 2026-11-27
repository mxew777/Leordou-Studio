# 𝐋𝐞𝐨𝐫𝐝𝐨𝐮 ⃟⛧ 𝐒𝐭𝐮𝐝𝐢𝐨

A gothic monochrome Android sticker studio.

- Select multiple images and keep the full image proportionally inside a transparent 512×512 canvas.
- Encode static WebP stickers under WhatsApp's 100KB per-sticker limit.
- Split selections into packs of up to 30 stickers.
- Create a 96×96 PNG tray icon and expose packs through a WhatsApp-compatible Android ContentProvider.
- Add an eligible pack to WhatsApp or WhatsApp Business from the app.
- Keep gallery copies under Pictures/Leordou Studio.

A WhatsApp sticker pack needs at least 3 stickers; packs are capped at 30 stickers.

## Build
GitHub Actions builds a debug APK on pushes to main and manual workflow dispatches.
