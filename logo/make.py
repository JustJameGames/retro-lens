from PIL import Image, ImageDraw
S=1024
im=Image.new("RGBA",(S,S),(0,0,0,0)); d=ImageDraw.Draw(im)
d.rounded_rectangle((0,0,S,S),radius=230,fill=(28,31,38))
# antennas
d.line((420,250,330,110),fill=(154,163,178),width=30); d.line((604,250,694,110),fill=(154,163,178),width=30)
d.ellipse((310,90,350,130),fill=(154,163,178)); d.ellipse((674,90,714,130),fill=(154,163,178))
# feet
d.rounded_rectangle((300,800,380,860),radius=14,fill=(120,128,142)); d.rounded_rectangle((644,800,724,860),radius=14,fill=(120,128,142))
# wooden cabinet with grain
d.rounded_rectangle((150,240,874,820),radius=110,fill=(200,115,46))
for y in range(270,800,34): d.line((200,y,824,y),fill=(184,102,38),width=6)
d.rounded_rectangle((150,240,874,820),radius=110,outline=(150,82,30),width=14)
# screen bezel and screen
d.rounded_rectangle((210,300,814,760),radius=90,fill=(48,52,62))
d.rounded_rectangle((235,325,789,735),radius=78,fill=(30,34,44))
# lens
cx,cy=512,530
for r,c in [(190,(17,19,26)),(176,(111,179,255)),(160,(17,19,26)),(128,(29,42,68)),(118,(59,92,154)),(108,(29,42,68)),(66,(10,12,16))]:
    d.ellipse((cx-r,cy-r,cx+r,cy+r),fill=c)
# rgb glints and highlight
d.ellipse((cx-28-12,cy+24-12,cx-28+12,cy+24+12),fill=(255,75,75))
d.ellipse((cx+28-12,cy+24-12,cx+28+12,cy+24+12),fill=(63,212,107))
d.ellipse((cx-12,cy-24-12,cx+12,cy-24+12),fill=(75,139,255))
d.ellipse((cx-95,cy-105,cx-55,cy-65),fill=(255,255,255))
# scanlines on screen glass edge
for y in range(340,725,16): d.line((250,y,290,y),fill=(38,42,54),width=4); d.line((734,y,774,y),fill=(38,42,54),width=4)
im.save("logo/retro-lens-1024.png")
base="E:/ES-DE Windows/Tools/DuoStyle-app/res/"
import os
for name,px in [("mdpi",48),("hdpi",72),("xhdpi",96),("xxhdpi",144),("xxxhdpi",192)]:
    os.makedirs(base+"mipmap-"+name,exist_ok=True)
    im.resize((px,px),Image.LANCZOS).save(base+"mipmap-"+name+"/ic_launcher.png")
im.resize((512,512),Image.LANCZOS).save("logo/preview.png")
