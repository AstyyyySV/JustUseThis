# Bakes the line art of the Visuals tiles. Run from the repository root: python3 tools/art.py
import base64, pathlib
from playwright.sync_api import sync_playwright

root = pathlib.Path(__file__).resolve().parent.parent
out = root/'src/main/resources/assets/jtu/textures/gui/art'
out.mkdir(parents=True, exist_ok=True)
font = base64.b64encode((root/'src/main/resources/assets/jtu/font/poppins.ttf').read_bytes()).decode()

W = 'fill="none" stroke="#fff" stroke-width="1.3" stroke-linecap="round" stroke-linejoin="round"'
R = '#DC143C'
def p(d, o=1): return f'<path d="{d}" {W} opacity="{o}"/>'
def c(x, y, r, o=1): return f'<circle cx="{x}" cy="{y}" r="{r}" {W} opacity="{o}"/>'
def e(x, y, rx, ry, o=1): return f'<ellipse cx="{x}" cy="{y}" rx="{rx}" ry="{ry}" {W} opacity="{o}"/>'
def b(x, y, w, h, rx=2, o=1): return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{rx}" {W} opacity="{o}"/>'
def dot(x, y, r=2.2, fill=R, o=1): return f'<circle cx="{x}" cy="{y}" r="{r}" fill="{fill}" opacity="{o}"/>'
def t(x, y, s, size=9, o=1, anchor='middle'): return f'<text x="{x}" y="{y}" text-anchor="{anchor}" font-family="P" font-size="{size}" fill="#fff" opacity="{o}">{s}</text>'
def man(x=60, y=12, o=1): return c(x, y+4, 4.5, o)+p(f'M{x-8} {y+30}v-12a8 8 0 0 1 16 0v12', o)

ART = {
 'anti_debuff': p('M34 26C46 10 74 10 86 26C74 42 46 42 34 26Z')+c(60,26,7)+p('M42 42 80 10')+dot(60,26),
 'armor': p('M28 16c2-8 18-8 20 0v10h-6v-4h-8v4h-6Z')+p('M58 10l8 3h8l8-3 8 9-7 5v18H63V24l-7-5Z')+dot(73,30)+p('M36 36h8v6h-8Z', .35),
 'array_list': p('M66 12h38')+p('M76 22h28', .75)+p('M58 32h46', .5)+p('M82 42h22', .3)+p('M110 9v36', .35)+dot(110,12),
 'atmosphere': p('M16 34c14-12 28 8 44-2s28-12 44-2', .9)+p('M16 42c14-10 30 6 46-1s28-8 42-1', .4)+dot(34,16,1.4,'#fff',.7)+dot(52,10,1,'#fff',.4)+dot(78,17,1.8)+dot(94,9,1,'#fff',.6),
 'coordinates': p('M36 40V12M36 40h30M36 40 22 48', .7)+dot(36,40)+t(72,22,'124  64',10,1,'start')+t(72,36,'-310',10,.5,'start'),
 'dynamic_island': '<rect x="26" y="16" width="68" height="20" rx="10" '+W+'/>'+dot(38,26,4)+p('M48 23h22')+p('M48 30h14', .4)+p('M80 30v-4M84 31v-9M88 29v-3', .8),
 'esp': p('M22 6v40', .35)+p('M46 9h-6v6M74 9h6v6M46 45h-6v-6M74 45h6v-6')+man(60,12,.8)+dot(84,26),
 'full_bright': c(60,26,9)+p('M60 6v6M60 40v6M40 26h6M74 26h6M46 12l4 4M70 36l4 4M46 40l4-4M70 16l4-4', .7)+dot(60,26,3),
 'hit_fx': p('M51 13h18v26H51Z')+p('M40 16l-8-4M40 26H30M80 16l8-4M80 26h10M40 36l-8 4M80 36l8 4', .55)+dot(60,26,3),
 'jump_circles': e(60,34,12,4)+e(60,34,28,9,.6)+e(60,34,46,15,.28)+p('M60 8v20')+dot(60,34,2),
 'key_binds': b(24,16,18,18,4)+t(33,29,'R',10)+b(51,16,18,18,4,.55)+t(60,29,'G',10,.55)+b(78,16,18,18,4,.3)+t(87,29,'X',10,.3)+dot(33,40,1.6),
 'keystrokes': b(52,6,16,15,4)+t(60,17,'W')+'<rect x="34" y="24" width="16" height="15" rx="4" fill="#fff"/><text x="42" y="35" text-anchor="middle" font-family="P" font-size="9" fill="#121216">A</text>'+b(52,24,16,15,4)+b(70,24,16,15,4)+t(60,35,'S')+t(78,35,'D')+p('M40 45h40', .4)+dot(92,13,1.8),
 'name_tags': b(34,6,52,14,7)+t(60,16,'Steve  14.5',7.5)+p('M46 24h28', .3)+p('M46 24h19')+man(60,24,.55)+dot(86,6,1.8),
 'notifications': b(24,14,72,24,8)+c(38,26,6)+p('M35 26l2 2 4-4')+p('M50 22h34')+p('M50 30h22', .4)+dot(96,14),
 'outline_esp': c(60,14,7)+p('M46 46V34a14 14 0 0 1 28 0v12')+c(60,14,11,.3)+p('M42 46V33a18 18 0 0 1 36 0v13', .3)+dot(60,14),
 'outlines': p('M60 10l18 9v18l-18 9-18-9V19Z')+p('M42 19l18 9 18-9M60 28v18', .55)+p('M60 4l24 12v24l-24 12-24-12V16Z', .25)+dot(60,28),
 'potions': p('M50 8h10M52 8v9a13 13 0 1 0 6 0V8')+p('M43 30h24', .5)+dot(55,35,2.6)+t(84,26,'1:12',10)+t(84,38,'0:45',8,.45),
 'stats': p('M28 42h64', .4)+p('M36 42V30M46 42V22M56 42V26M66 42V14M76 42V20M86 42V10')+dot(86,10)+t(32,16,'60',11,.8),
 'swing_speed': p('M20 40C38 6 84 4 102 28')+p('M28 42C44 16 80 14 96 33', .35)+dot(102,28,2.6),
 'target_esp': man(60,11,.75)+e(60,30,24,7)+e(60,18,17,5,.45)+dot(84,30)+dot(36,30,1.6,'#fff'),
 'target_hud': b(22,13,76,27,7)+b(28,18,17,17,4,.6)+p('M51 20h24')+p('M51 27h14', .4)+p('M51 34h40', .25)+p('M51 34h29')+dot(91,20),
 'trajectories': '<path d="M20 42C40 4 76 4 98 34" '+W+' stroke-dasharray="3 5"/>'+e(98,38,10,3.4,.7)+p('M20 42l-2-8M20 42l8-2')+dot(98,34),
 'watermark': '<path d="M40 11c1.3 9 6 13.700 15 15-9 1.300-13.700 6-15 15-1.3-9-6-13.700-15-15 9-1.3 13.700-6 15-15Z" '+W+'/>'+dot(40,26)+p('M64 22h34')+p('M64 31h22', .4),
}

ART.update({
 'china_hat': man(60,18,.6)+p('M36 20 60 5l24 15')+e(60,20,24,5)+dot(60,5),
 'combo_counter': t(52,35,'7',26)+t(72,30,'combo',9,.5,'start')+p('M38 44h44', .25)+p('M38 44h30')+dot(90,14),
 'sword_cooldown': p('M60 4v12M54 10h12')+b(36,30,48,7,3.5,.4)+'<rect x="36" y="30" width="32" height="7" rx="3.5" fill="#fff"/>'+dot(76,33.5),
 'custom_crosshair': p('M60 8v10M60 34v10M42 26h10M68 26h10')+c(60,26,14,.3)+dot(60,26),
 'crystal_burst': p('M60 17l8 9-8 9-8-9Z')+c(60,26,17,.55)+c(60,26,25,.22)+p('M28 26h-8M92 26h8M60 2v3', .5)+dot(60,26),
 'crystal_glow': p('M60 8l14 18-14 18-14-18Z')+p('M46 26h28M60 8l-5 18 5 18 5-18Z', .45)+p('M36 14l4 4M84 14l-4 4M36 38l4-4M84 38l-4-4', .5)+dot(60,26),
 'fireflies': man(60,13,.45)+dot(34,14,2,'#fff')+dot(84,11,1.4,'#fff',.7)+dot(92,32,2.4)+dot(28,36,1.3,'#fff',.6)+dot(46,8,1,'#fff',.5)+dot(76,42,1.6,'#fff',.8)+c(34,14,5,.25)+c(92,32,6,.25),
 'hit_burst': p('M60 26l-7-13M60 26l13-8M60 26l12 10M60 26l-14 8M60 26l-16-4M60 26l2 15M60 26l2-17')+dot(46,9,1.3,'#fff')+dot(80,27,1.3,'#fff')+dot(60,26,3),
 'hit_marker': p('M50 16l6 6M70 16l-6 6M50 36l6-6M70 36l-6-6')+t(86,17,'-7.5',10,1,'start')+t(34,42,'-6',8,.45)+dot(60,26),
 'landing_marker': p('M60 4v24M53 21l7 7 7-7')+e(60,39,22,7)+e(60,39,11,3.5,.55)+dot(60,39),
 'mace_hud': p('M30 42 48 24')+b(46,9,17,17,4)+b(70,18,40,18,6,.5)+t(90,31,'24.5',10)+dot(63,9),
 'shockwave': e(60,36,10,3.5)+e(60,36,25,8,.65)+e(60,36,40,13,.35)+p('M60 6v20M54 20l6 6 6-6')+dot(60,36),
 'sword_slash': p('M28 44C36 14 66 2 96 10C70 12 50 24 42 46Z')+p('M36 46C48 26 70 20 92 24', .35)+dot(96,10),
 'tracers': p('M60 48 34 17M60 48 60 9M60 48 90 22', .55)+b(29,7,10,14,2)+b(55,1,10,12,2)+b(85,12,10,14,2)+dot(60,48,2.6),
 'trail': man(84,9,.85)+p('M22 38c14 0 18-10 32-8s14 8 22 4')+p('M20 44c16 2 22-6 34-5s14 6 22 3', .35)+dot(22,38),
 'low_health_glow': b(20,5,80,42,8)+b(26,10,68,32,6,.35)+b(32,15,56,22,5,.14)+p('M60 33l-8-8a5.2 5.2 0 0 1 8-6 5.2 5.2 0 0 1 8 6Z')+dot(60,26),
})

STAR = 'M12 1c1.2 6.600 4.400 9.800 11 11-6.600 1.200-9.800 4.400-11 11-1.200-6.600-4.400-9.800-11-11 6.600-1.200 9.800-4.400 11-11Z'

with sync_playwright() as play:
    browser = play.chromium.launch()
    for width in (273, 364, 455, 546):
        height = width * 62 // 182
        page = browser.new_page(viewport={'width': width, 'height': height})
        for name, body in ART.items():
            page.set_content(f'<style>@font-face{{font-family:P;src:url(data:font/ttf;base64,{font})}}body{{margin:0}}</style>'
                             f'<svg width="{width}" height="{height}" viewBox="-16 0 152 52">{body}</svg>')
            page.evaluate('document.fonts.ready')
            page.screenshot(path=str(out/f'{name}_{width}.png'), omit_background=True)
        page.close()
    for size in (32, 44, 66, 88):
        page = browser.new_page(viewport={'width': size, 'height': size})
        page.set_content(f'<style>body{{margin:0}}</style><svg width="{size}" height="{size}" viewBox="0 0 24 24">'
                         f'<mask id="m"><rect width="24" height="24" fill="#fff"/><circle cx="12" cy="12" r="2.3" fill="#000"/></mask>'
                         f'<path d="{STAR}" fill="#fff" mask="url(#m)"/></svg>')
        page.screenshot(path=str(out.parent/f'mark_{size}.png'), omit_background=True)
        page.close()
    browser.close()
print(len(ART), 'pictures')
