# Bakes the menu icon sheets. Shapes follow the Lucide style (ISC licence): 24x24, 2px round strokes.
# Run from the repository root: python3 tools/icons.py
import io, pathlib, re
from PIL import Image
from playwright.sync_api import sync_playwright

def p(d): return f'<path d="{d}"/>'
def c(x, y, r, fill=False): return f'<circle cx="{x}" cy="{y}" r="{r}"' + (' fill="#fff"' if fill else '') + '/>'
def r(x, y, w, h, rx=1): return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{rx}"/>'

ICONS = {
 'search': c(11,11,8)+p('m21 21-4.3-4.3'),
 'star': '<path fill="#fff" d="M11.5 2.3a.53.53 0 0 1 .95 0l2.31 4.68a2.12 2.12 0 0 0 1.6 1.16l5.16.75a.53.53 0 0 1 .3.91l-3.74 3.64a2.12 2.12 0 0 0-.61 1.88l.88 5.14a.53.53 0 0 1-.77.56l-4.62-2.43a2.12 2.12 0 0 0-1.97 0L6.4 21.02a.53.53 0 0 1-.77-.56l.88-5.14a2.12 2.12 0 0 0-.61-1.88L2.16 9.8a.53.53 0 0 1 .29-.91l5.17-.75a2.12 2.12 0 0 0 1.6-1.16z"/>',
 'user': c(12,8,5)+p('M20 21a8 8 0 0 0-16 0'),
 'grid': r(3,3,7,7)+r(14,3,7,7)+r(14,14,7,7)+r(3,14,7,7),
 'x': p('M18 6 6 18')+p('m6 6 12 12'),
 'settings': c(12,12,3)+p('M12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.73.73l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.22.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2z'),
 'crosshair': c(12,12,10)+p('M22 12h-4M6 12H2M12 6V2M12 22v-4'),
 'maximize': p('M15 3h6v6M9 21H3v-6M21 3l-7 7M3 21l7-7'),
 'plus': p('M5 12h14M12 5v14'),
 'minus': p('M5 12h14'),
 'eye': p('M2.06 12.35a1 1 0 0 1 0-.7 10.75 10.75 0 0 1 19.88 0 1 1 0 0 1 0 .7 10.75 10.75 0 0 1-19.88 0')+c(12,12,3),
 'cart': p('M3 8h18l-2.2 8H5.2z')+p('M3 8 2 5')+c(7.5,19.5,1.8)+c(16.5,19.5,1.8),
 'folder': p('M20 20a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-7.9a2 2 0 0 1-1.69-.9L9.6 3.9A2 2 0 0 0 7.93 3H4a2 2 0 0 0-2 2v13a2 2 0 0 0 2 2Z'),
 'save': p('M15.2 3a2 2 0 0 1 1.4.6l3.8 3.8a2 2 0 0 1 .6 1.4V19a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z')+p('M17 21v-7a1 1 0 0 0-1-1H8a1 1 0 0 0-1 1v7M7 3v4a1 1 0 0 0 1 1h7'),
 'zap': p('M4 14a1 1 0 0 1-.78-1.63l9.9-10.2a.5.5 0 0 1 .86.46l-1.92 6.02A1 1 0 0 0 13 10h7a1 1 0 0 1 .78 1.63l-9.9 10.2a.5.5 0 0 1-.86-.46l1.92-6.02A1 1 0 0 0 11 14z'),
 'keyboard': r(2,4,20,16,2)+p('M6 8h.01M10 8h.01M14 8h.01M18 8h.01M8 12h.01M12 12h.01M16 12h.01M7 16h10'),
 'anchor': p('M12 22V8M5 12H2a10 10 0 0 0 20 0h-3')+c(12,5,3),
 'target': c(12,12,10)+c(12,12,6)+c(12,12,2),
 'pointer': p('M4.04 4.69a.5.5 0 0 1 .65-.65l15.5 6.5a.5.5 0 0 1-.06.95l-6.16 1.53a2 2 0 0 0-1.44 1.44l-1.52 6.16a.5.5 0 0 1-.95.06z'),
 'strafe': p('M8 3 4 7l4 4M4 7h16M16 21l4-4-4-4M20 17H4'),
 'monitor': r(2,3,20,14,2)+p('M8 21h8M12 17v4'),
 'gem': p('M6 3h12l4 6-10 13L2 9ZM11 3 8 9l4 13 4-13-3-6M2 9h20'),
 'shield': p('M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z'),
 'flask': p('M10 2v7.53a2 2 0 0 1-.21.9L4.72 20.55A1 1 0 0 0 5.62 22h12.76a1 1 0 0 0 .9-1.45l-5.07-10.12a2 2 0 0 1-.21-.9V2M8.5 2h7M7 16h10'),
 'bot': p('M12 8V4H8')+r(4,8,16,12,2)+p('M2 14h2M20 14h2M15 13v2M9 13v2'),
 'apple': p('M12 20.94c1.5 0 2.75 1.06 4 1.06 3 0 6-8 6-12.22A4.91 4.91 0 0 0 17 5c-2.22 0-4 1.44-5 2-1-.56-2.78-2-5-2a4.9 4.9 0 0 0-5 4.78C2 14 5 22 8 22c1.25 0 2.5-1.06 4-1.06Z')+p('M10 2c1 .5 2 2 2 5'),
 # The Minecraft mace: a blocky head with corner studs on a long diagonal grip.
 'mace': p('M15.5 2.5 21.5 8.5 15.5 14.5 9.5 8.5Z')+c(15.5,8.5,2,True)+p('M20 4l1.8-1.8M20 13l1.8 1.8M11 4 9.200 2.200')+p('M12.500 11.500 4 20')+p('m2.500 18.500 3 3'),
 'footprints': p('M4 16v-2.38C4 11.5 2.97 10.5 3 8c.03-2.72 1.49-6 4.5-6C9.37 2 10 3.8 10 5.5c0 3.11-2 5.66-2 8.68V16a2 2 0 1 1-4 0ZM20 20v-2.38c0-2.12 1.03-3.12 1-5.62-.03-2.72-1.49-6-4.5-6C14.63 6 14 7.8 14 9.5c0 3.11 2 5.66 2 8.68V20a2 2 0 1 0 4 0ZM16 17h4M4 13h4'),
 'wind': p('M12.8 19.6A2 2 0 1 0 14 16H2M17.5 8a2.5 2.5 0 1 1 2 4H2M9.8 4.4A2 2 0 1 1 11 8H2'),
 'sword': p('M14.5 17.5 3 6V3h3l11.5 11.5M13 19l6-6M16 16l4 4M19 21l2-2'),
 'swords': p('M14.5 17.5 3 6V3h3l11.5 11.5M13 19l6-6M16 16l4 4M19 21l2-2M14.5 6.5 18 3h3v3l-3.5 3.5M5 14l4 4M7 17l-3 3M3 19l2 2'),
 'axe': p('m14 12-8.5 8.5a2.12 2.12 0 1 1-3-3L11 9M15 13 9 7l4-4 6 6h3a8 8 0 0 1-7 7z'),
 'droplet': p('M12 22a7 7 0 0 0 7-7c0-2-1-3.9-3-5.5s-3.5-4-4-6.5c-.5 2.5-2 4.9-4 6.5C6 11.1 5 13 5 15a7 7 0 0 0 7 7z'),
 'bomb': c(11,13,9)+p('M14.35 4.65 16.3 2.7a2.41 2.41 0 0 1 3.4 0l1.6 1.6a2.4 2.4 0 0 1 0 3.4l-1.95 1.95M22 2l-1.5 1.5'),
 'flame': p('M8.5 14.5A2.5 2.5 0 0 0 11 12c0-1.38-.5-2-1-3-1.07-2.14-.22-4.05 2-6 .5 2.5 2 4.9 4 6.5 2 1.6 3 3.5 3 5.5a7 7 0 1 1-14 0c0-1.15.43-2.29 1-3a2.5 2.5 0 0 0 2.5 2.5z'),
 'bow': p('M17 3h4v4M18.6 5.4 4 20M6 3c8 1 14 7 15 15M6 3l15 15M3 17l4 0 0 4'),
 'heart': p('M19 14c1.49-1.46 3-3.21 3-5.5A5.5 5.5 0 0 0 16.5 3c-1.76 0-3 .5-4.5 2-1.5-1.5-2.74-2-4.5-2A5.5 5.5 0 0 0 2 8.5c0 2.3 1.5 4.05 3 5.5l7 7Z'),
 'box': p('M21 8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16ZM3.3 7l8.7 5 8.7-5M12 22V12'),
 'potion': p('M9 2h6M10 2v5.3a7 7 0 1 0 4 0V2M6 14h12'),
 'refresh': p('M3 12a9 9 0 0 1 15-6.7L21 8M21 3v5h-5M21 12a9 9 0 0 1-15 6.7L3 16M8 16H3v5'),
 'history': p('M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8M3 3v5h5M12 7v5l4 2'),
 'rocket': p('M4.5 16.5c-1.5 1.26-2 5-2 5s3.74-.5 5-2c.71-.84.7-2.13-.09-2.91a2.18 2.18 0 0 0-2.91-.09zM12 15l-3-3a22 22 0 0 1 2-3.95A12.88 12.88 0 0 1 22 2c0 2.72-.78 7.5-6 11a22.35 22.35 0 0 1-4 2zM9 12H4s.55-3.03 2-4c1.62-1.08 5 0 5 0M12 15v5s3.03-.55 4-2c1.08-1.62 0-5 0-5'),
 'pearl': c(12,12,9)+c(12,12,3,True)+p('M7.5 9a5.5 5.5 0 0 1 3-2.5'),
 'web': p('M12 2v20M2 12h20M4.9 4.9l14.2 14.2M19.1 4.9 4.9 19.1')+p('M12 7 8.5 8.5 7 12l1.5 3.5L12 17l3.5-1.5L17 12l-1.5-3.5Z'),
 'pickaxe': p('M14.53 12.47 7 20a2.12 2.12 0 0 1-3-3l7.53-7.53M14 4c3 0 6 1.5 8 5-3-1.5-5-1.8-7.5-.5l-4-4C11.500 4.100 12.7 4 14 4zM18.5 9c1 2 1.800 4.500 1.500 8-1.200-3-2.500-5-4.500-6'),
 'layers': p('m12.83 2.18a2 2 0 0 0-1.66 0L2.6 6.08a1 1 0 0 0 0 1.83l8.58 3.91a2 2 0 0 0 1.66 0l8.58-3.9a1 1 0 0 0 0-1.83zM2 12l9.17 4.17a2 2 0 0 0 1.66 0L22 12M2 17l9.17 4.17a2 2 0 0 0 1.66 0L22 17'),
 'users': c(9,7,4)+p('M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2M22 21v-2a4 4 0 0 0-3-3.87M16 3.13a4 4 0 0 1 0 7.75'),
 'chart': p('M3 3v16a2 2 0 0 0 2 2h16M18 17V9M13 17V5M8 17v-3'),
 'code': p('m16 18 6-6-6-6M8 6l-6 6 6 6'),
}
# Font Awesome code points the screens already use, mapped to the shapes above; e0xx are the added ones.
CODES = {0xf002:'search',0xf005:'star',0xf007:'user',0xf009:'grid',0xf00d:'x',0xf013:'settings',0xf05b:'crosshair',
 0xf065:'maximize',0xf067:'plus',0xf068:'minus',0xf06e:'eye',0xf07a:'cart',0xf07b:'folder',0xf0c7:'save',0xf0e7:'zap',
 0xf11c:'keyboard',0xf13d:'anchor',0xf140:'target',0xf245:'pointer',0xf362:'strafe',0xf390:'monitor',0xf3a5:'gem',
 0xf3ed:'shield',0xf521:'flask',0xf544:'bot',0xf5d1:'apple',0xf6e3:'mace',0xf70c:'footprints',0xf72e:'wind'}
for i, name in enumerate(['sword','swords','axe','droplet','bomb','flame','bow','heart','box','potion','refresh',
                          'history','rocket','pearl','web','pickaxe','layers','users','chart','code']):
    CODES[0xe001 + i] = name

root = pathlib.Path(__file__).resolve().parent.parent
out = root/'src/main/resources/assets/jtu/textures/gui'
codes = sorted(CODES)
cells = [14,16,18,20,22,24,28,32,36,44,64,96]
with sync_playwright() as play:
    browser = play.chromium.launch()
    for cell in cells:
        size = round(cell * .9)
        page = browser.new_page(viewport={'width': cell*8, 'height': cell*((len(codes)+7)//8)})
        body = ''.join(
            f'<svg style="position:absolute;left:{i%8*cell+(cell-size)//2}px;top:{i//8*cell+(cell-size)//2}px" width="{size}" height="{size}" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="{2.3 if cell < 24 else 2}" stroke-linecap="round" stroke-linejoin="round">{ICONS[CODES[code]]}</svg>'
            for i, code in enumerate(codes))
        page.set_content('<body style="margin:0;background:transparent">' + body)
        png = page.screenshot(omit_background=True)
        alpha = Image.open(io.BytesIO(png)).convert('RGBA').getchannel('A')
        sheet = Image.new('RGBA', alpha.size, (255,255,255,0))
        sheet.putalpha(alpha)
        sheet.save(out/f'icons{cell}.png')
        page.close()
    browser.close()

java = root/'src/main/java/cc/jtu/GuiBase.java'
text = java.read_text()
text = re.sub(r'int\[\] GLYPHS = \{[^}]*\};', 'int[] GLYPHS = {' + ', '.join(f'0x{c:04x}' for c in codes) + '};', text)
java.write_text(text)
if __name__ == '__main__':
    print(len(codes), 'icons')
