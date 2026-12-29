-- Example script: a small fight HUD. Edit it or copy it, then use "Reload Scripts".
name = "Example HUD"
description = "Health, combo and target distance"

local showTarget = setting.toggle("Show Target", true)
local y = setting.slider("Height", 40, 300, 90, 5)

function onRender()
  local top = y()
  hud.rect(4, top, 110, 36, 0xC0101014)
  hud.text("HP " .. math.floor(player.health() + 0.5) .. "   combo " .. player.combo(), 9, top + 6, 0xFFFFFF)

  local enemy = showTarget() and target.nearest(8)
  if enemy then
    hud.text(enemy.name .. "  " .. string.format("%.1f", enemy.distance) .. "m", 9, top + 20, 0x9A9AA5)
  end
end
