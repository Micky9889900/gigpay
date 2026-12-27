"""Compose premium Play Store artwork around unmodified rendered app screens."""
from pathlib import Path
import math
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont, ImageOps

ROOT = Path(__file__).resolve().parents[1]
STORE = ROOT / "docs/store"
RAW = STORE / "screenshots-916"
OUT = STORE / "screenshots-premium"
OUT.mkdir(parents=True, exist_ok=True)

F = Path("/usr/share/fonts/truetype/sand-box/google")
HEAD = str(F / "Anton/Anton-Regular.ttf")
BOLD = str(F / "Poppins/Poppins-ExtraBold.ttf")
SEMI = str(F / "Poppins/Poppins-SemiBold.ttf")
FA = "/usr/share/fonts/truetype/sand-box/custom/FontAwesome/fontawesome-webfont.ttf"
GREEN = (57, 255, 20)
LIME = (124, 252, 0)
AMBER = (255, 196, 0)
WHITE = (255, 255, 255)

I = dict(eur=0xf153, chart=0xf080, clock=0xf017, check=0xf058, ban=0xf05e,
         bike=0xf206, moto=0xf21c, pin=0xf041, fire=0xf06d, trophy=0xf091,
         share=0xf064, calc=0xf1ec, globe=0xf0ac, battery=0xf240, bolt=0xf0e7,
         money=0xf0d6, shield=0xf132, road=0xf018, warn=0xf071, down=0xf165,
         calendar=0xf073, file=0xf1c1, line=0xf201, car=0xf1b9)

def font(path, size):
    return ImageFont.truetype(path, size)

def fit(path, text, size, width):
    while size > 10 and font(path, size).getlength(text) > width:
        size -= 1
    return font(path, size)

def cover(im, size):
    return ImageOps.fit(im.convert("RGB"), size, Image.Resampling.LANCZOS).convert("RGBA")

def glow_shape(base, mask, color, radius=20, strength=1.0):
    alpha = mask.filter(ImageFilter.GaussianBlur(radius))
    if strength != 1:
        alpha = alpha.point(lambda v: min(255, int(v * strength)))
    layer = Image.new("RGBA", base.size, tuple(color) + (0,))
    layer.putalpha(alpha)
    base.alpha_composite(layer)

def gradient(size, top, bottom):
    w, h = size
    t = np.linspace(0, 1, h)[:, None, None]
    a = np.array(top)[None, None, :] * (1-t) + np.array(bottom)[None, None, :] * t
    a = np.repeat(a, w, axis=1)
    return Image.fromarray(np.dstack([a, np.full((h,w),255)]).astype("uint8"), "RGBA")

def text3d(base, xy, text, fnt, colors=(WHITE, LIME), glow=GREEN, depth=9, stroke=3):
    x, y = xy
    mask = Image.new("L", base.size, 0)
    d = ImageDraw.Draw(mask)
    d.text((x,y), text, font=fnt, anchor="mm", fill=255)
    outline = Image.new("L", base.size, 0)
    ImageDraw.Draw(outline).text((x,y), text, font=fnt, anchor="mm", fill=255, stroke_width=stroke, stroke_fill=255)
    glow_shape(base, outline, glow, 18, 1.25)
    glow_shape(base, outline, glow, 5, .8)
    dark = Image.new("RGBA", base.size, (0,0,0,255))
    for k in range(depth, 0, -1):
        shifted = Image.new("L", base.size, 0)
        shifted.paste(outline, (0,k))
        col = (8+int(18*(1-k/max(depth,1))), 45+int(45*(1-k/max(depth,1))), 5, 255)
        if glow == AMBER:
            col = (70+int(65*(1-k/max(depth,1))), 38+int(35*(1-k/max(depth,1))), 0, 255)
        layer=Image.new("RGBA",base.size,col)
        layer.putalpha(shifted)
        base.alpha_composite(layer)
    dark.putalpha(outline)
    base.alpha_composite(dark)
    bb=mask.getbbox()
    if bb:
        g=gradient((base.width, max(1,bb[3]-bb[1])), colors[0], colors[1])
        full=Image.new("RGBA",base.size,(0,0,0,0))
        full.paste(g,(0,bb[1]))
        full.putalpha(mask)
        base.alpha_composite(full)

def cutout(im, box):
    c=im.convert("RGB").crop(box)
    a=np.asarray(c).astype(np.float32)
    mx=a.max(axis=2)
    alpha=np.clip((mx-8)/55,0,1)
    # Feather the crop boundaries.
    h,w=alpha.shape
    yy,xx=np.mgrid[0:h,0:w]
    edge=np.minimum.reduce([xx, w-1-xx, yy, h-1-yy]).astype(np.float32)
    alpha*=np.clip(edge/45,0,1)
    nx=(xx-w/2)/(w/2)
    ny=(yy-h/2)/(h/2)
    radial=np.sqrt(nx**2+ny**2)
    alpha*=np.clip((1.15-radial)/.30,0,1)
    rgb=a
    return Image.fromarray(np.dstack([rgb,alpha*255]).astype("uint8"),"RGBA")

vertical=Image.open(STORE/"artwork/riders-vertical.jpg").convert("RGB")
wide=Image.open(STORE/"artwork/riders-wide.jpg").convert("RGB")
vw,vh=vertical.size
riders=cutout(vertical,(int(vw*.10),int(vh*.49),vw,vh))
ww,wh=wide.size
wide_riders=cutout(wide,(int(ww*.45),int(wh*.08),ww,int(wh*.90)))

slides=[
 ("01-real-profit.png","01-cockpit-home.png",["KNOW YOUR","REAL PROFIT"],"See what every delivery really pays",
  [("eur","Net profit"),("chart","Compare apps"),("fire","Daily streaks")],"RIDE SMARTER. KEEP MORE."),
 ("02-check-every-order.png","02-offer-judge-accept.png",["WORTH IT?","CHECK EVERY ORDER"],"Get an instant verdict before you accept",
  [("bolt","Instant check"),("eur","Profit per km"),("check","Clear verdict")],"ACCEPT THE ORDERS THAT PAY."),
 ("03-skip-lowball-orders.png","03-offer-judge-decline.png",["SKIP THE","LOWBALL ORDERS"],"Spot orders that cost you time and money",
  [("down","Low pay alerts"),("clock","Value your time"),("shield","Your own target")],"YOUR TIME IS WORTH MORE."),
 ("04-best-hours.png","04-insights-heatmap.png",["FIND YOUR","BEST HOURS"],"Learn when your deliveries pay the most",
  [("calendar","Best days"),("clock","Peak hours"),("chart","Your own data")],"RIDE WHEN IT PAYS BEST."),
 ("05-track-km.png","05-shifts-odometer.png",["TRACK KM,","NO GPS DRAIN"],"Log distance and shifts in seconds",
  [("road","Mileage log"),("battery","Save battery"),("file","Export reports")],"KEEP YOUR PHONE READY TO RIDE."),
 ("06-tax-set-aside.png","10-tax-set-aside.png",["TAX SET-ASIDE","IN 16 COUNTRIES"],"Know how much to save from your earnings",
  [("calc","Tax reserve"),("globe","16 countries"),("money","Money left over")],"BE READY FOR TAX TIME."),
 ("07-bike-scooter-riders.png","11-bike-profile.png",["BUILT FOR BIKE &","SCOOTER RIDERS"],"Bike, e-bike, scooter and moto cost profiles",
  [("bike","Bike & e-bike"),("moto","Scooter & moto"),("car","Cars & vans too")],"MADE FOR EVERY DELIVERY RIDE."),
 ("08-share-weekly-win.png","07-weekly-share-card.png",["SHARE YOUR","WEEKLY WIN"],"Turn your weekly profit into a shareable card",
  [("trophy","Weekly goals"),("fire","Build streaks"),("share","Share your card")],"EVERY DELIVERY ADDS UP."),
]

def badge(base,cx,cy,icon,label,color):
    r=65
    m=Image.new("L",base.size,0)
    ImageDraw.Draw(m).ellipse((cx-r,cy-r,cx+r,cy+r),outline=255,width=7)
    glow_shape(base,m,color,20,1.6)
    glow_shape(base,m,color,7,1.2)
    d=ImageDraw.Draw(base)
    d.ellipse((cx-r-3,cy-r+5,cx+r+3,cy+r+7),fill=(0,0,0,255))
    d.ellipse((cx-r,cy-r,cx+r,cy+r),fill=(5,15,6,255),outline=color,width=5)
    d.ellipse((cx-r+10,cy-r+10,cx+r-10,cy+r-10),outline=tuple(int(v*.35) for v in color),width=2)
    im=Image.new("L",base.size,0)
    ImageDraw.Draw(im).text((cx,cy),chr(I[icon]),font=font(FA,60),anchor="mm",fill=255)
    glow_shape(base,im,color,10,1.1)
    layer=Image.new("RGBA",base.size,color+(255,));layer.putalpha(im);base.alpha_composite(layer)
    f=fit(BOLD,label,23,174)
    d=ImageDraw.Draw(base)
    d.text((cx,cy+r+28),label,font=f,anchor="mm",fill=WHITE,stroke_width=3,stroke_fill=(0,0,0))

def make_slide(idx,s):
    name,src,lines,sub,badges,slogan=s
    base=Image.new("RGBA",(1080,1920),(0,3,1,255))
    trails=Image.new("RGBA",base.size,(0,0,0,0))
    td=ImageDraw.Draw(trails)
    for j in range(7):
        col=GREEN if j%3 else AMBER
        off=j*13
        td.line([( -20,1500+off),(80+off,1100),(35+off,650),(150+off,-20)],fill=col+(170 if j<3 else 80,),width=4 if j==1 else 2)
        td.line([(1100,300-off),(1010-off,700),(1060-off,1200),(940-off,1940)],fill=col+(170 if j<3 else 80,),width=4 if j==1 else 2)
    base.alpha_composite(trails.filter(ImageFilter.GaussianBlur(12)))
    base.alpha_composite(trails)

    # Ambient glow behind the phone.
    m=Image.new("L",base.size,0)
    ImageDraw.Draw(m).ellipse((210,450,1080,1700),fill=100)
    glow_shape(base,m,LIME,110,.8)

    # Header banner.
    banner=Image.new("L",base.size,0)
    bd=ImageDraw.Draw(banner)
    bd.rounded_rectangle((28,28,1052,350),radius=38,fill=255)
    panel=gradient((1080,1920),(8,25,7),(1,5,2))
    panel.putalpha(banner.point(lambda v:int(v*.94)))
    base.alpha_composite(panel)
    edge=Image.new("L",base.size,0)
    ImageDraw.Draw(edge).rounded_rectangle((28,28,1052,350),radius=38,outline=255,width=3)
    glow_shape(base,edge,GREEN,12,.8)
    el=Image.new("RGBA",base.size,GREEN+(255,));el.putalpha(edge);base.alpha_composite(el)

    for j,line in enumerate(lines):
        f=fit(HEAD,line,104,950)
        if j==0:
            text3d(base,(540,94),line,f,(WHITE,(190,255,165)),GREEN,8)
        else:
            text3d(base,(540,211),line,f,((255,239,110),AMBER),AMBER,8)
    sf=fit(SEMI,sub,29,950)
    ImageDraw.Draw(base).text((540,306),sub,font=sf,anchor="mm",fill=WHITE)

    # Phone mockup containing the actual rendered screen.
    screen=Image.open(RAW/src).convert("RGBA")
    assert screen.size==(1080,1920),(src,screen.size)
    sw=700
    sh=round(sw*1920/1080)
    bezel=15
    pw,ph=sw+2*bezel,sh+2*bezel
    px=244
    py=368
    # Keep the phone within the available area.
    if py+ph>1768:
        raise ValueError((py,ph))

    pm=Image.new("L",base.size,0)
    ImageDraw.Draw(pm).rounded_rectangle((px,py,px+pw,py+ph),radius=58,fill=255)
    glow_shape(base,pm,GREEN,32,1.0)
    d=ImageDraw.Draw(base)
    d.rounded_rectangle((px+pw-2,py+230,px+pw+7,py+340),radius=4,fill=(70,110,60,255))
    d.rounded_rectangle((px,py,px+pw,py+ph),radius=58,fill=(12,16,12,255),outline=GREEN,width=4)
    d.rounded_rectangle((px+6,py+6,px+pw-6,py+ph-6),radius=52,outline=(65,85,60,255),width=2)

    resized=screen.resize((sw,sh),Image.Resampling.LANCZOS)
    sm=Image.new("L",(sw,sh),0)
    ImageDraw.Draw(sm).rounded_rectangle((0,0,sw-1,sh-1),radius=43,fill=255)
    base.paste(resized,(px+bezel,py+bezel),sm)

    for j,(icon,label) in enumerate(badges):
        badge(base,116,570+j*350,icon,label,AMBER if j==1 else GREEN)

    # Bottom section: slogan on one side and fully visible riders on the other.
    bottom=py+ph
    top=bottom+8
    d=ImageDraw.Draw(base)
    # Darken the bottom area to remove distracting background fragments.
    shade=Image.new("RGBA",base.size,(0,3,1,0))
    al=np.zeros((1920,1080),dtype=np.uint8)
    for y in range(top-10,1920):
        al[y,:]=int(235*min(1,(y-(top-10))/30))
    shade.putalpha(Image.fromarray(al))
    base.alpha_composite(shade)

    fg=wide_riders.copy()
    fh=1914-top
    fg=fg.resize((round(fg.width*fh/fg.height),fh),Image.Resampling.LANCZOS)
    right=idx%2==0
    if right:
        base.alpha_composite(fg,(1070-fg.width,top))
        cx=(1080-fg.width)//2+8
    else:
        base.alpha_composite(ImageOps.mirror(fg),(10,top))
        cx=fg.width+(1080-fg.width)//2-8

    words=slogan.split()
    # Split into two balanced lines.
    candidates=[(" ".join(words[:k])," ".join(words[k:])) for k in range(1,len(words))]
    l1,l2=min(candidates,key=lambda pair:max(len(pair[0]),len(pair[1])))
    maxw=1080-fg.width-55
    cy=(top+1910)//2
    text3d(base,(cx,cy-43),l1,fit(HEAD,l1,76,maxw),(WHITE,LIME),GREEN,6)
    text3d(base,(cx,cy+43),l2,fit(HEAD,l2,76,maxw),((255,239,110),AMBER),AMBER,6)
    base.convert("RGB").save(OUT/name,optimize=True)
    print(name,"phone",px,py,pw,ph)

def feature():
    base=Image.new("RGBA",(1024,500),(0,0,0,255))
    # Fit the complete rider artwork on the right without cutting off either rider.
    crop=wide.crop((int(ww*.45),int(wh*.07),ww,int(wh*.96))).convert("RGB")
    ah=480
    crop=crop.resize((round(crop.width*ah/crop.height),ah),Image.Resampling.LANCZOS)
    if crop.width>475:
        crop=crop.resize((475,round(crop.height*475/crop.width)),Image.Resampling.LANCZOS)
    arr=np.asarray(crop).astype(np.float32)
    h,w=arr.shape[:2]
    yy,xx=np.mgrid[0:h,0:w].astype(np.float32)
    fade=np.minimum.reduce([
        np.clip(xx/65,0,1),
        np.clip((w-1-xx)/12,0,1),
        np.clip(yy/20,0,1),
        np.clip((h-1-yy)/20,0,1)
    ])
    layer=Image.fromarray(np.dstack([arr,fade*255]).astype("uint8"),"RGBA")
    base.alpha_composite(layer,(1024-w, (500-h)//2))

    lines=Image.new("RGBA",base.size,(0,0,0,0))
    d=ImageDraw.Draw(lines)
    for j in range(6):
        y=470+j*6
        col=GREEN if j%2==0 else AMBER
        d.line((0,y,600,y-65),fill=col+(130,),width=2)
    base.alpha_composite(lines.filter(ImageFilter.GaussianBlur(6)))
    base.alpha_composite(lines)

    src=Image.open(STORE/"icon-source-user-1024.png").convert("RGBA")
    small=Image.open(ROOT/"app/src/main/res/mipmap-xxxhdpi/ic_launcher.png").convert("RGBA")
    src.putalpha(small.getchannel("A").resize(src.size,Image.Resampling.LANCZOS))
    icon=src.resize((132,132),Image.Resampling.LANCZOS)
    imask=Image.new("L",base.size,0)
    imask.paste(icon.getchannel("A"),(32,48))
    glow_shape(base,imask,GREEN,16,.65)
    base.alpha_composite(icon,(32,48))

    logo=Image.open(ROOT/"app/src/main/res/drawable-nodpi/gigpay_logo.png").convert("RGBA")
    lw=350
    logo=logo.resize((lw,round(logo.height*lw/logo.width)),Image.Resampling.LANCZOS)
    base.alpha_composite(logo,(178,48+(132-logo.height)//2))

    title1="KNOW YOUR REAL PROFIT"
    f=fit(HEAD,title1,72,490)
    text3d(base,(32+f.getlength(title1)/2,250),title1,f,(WHITE,LIME),GREEN,5,2)
    d=ImageDraw.Draw(base)
    sub1="For bike, e-bike & scooter delivery riders"
    sub2="Check orders  •  Track km  •  Save for tax"
    d.text((34,312),sub1,font=fit(SEMI,sub1,25,485),fill=AMBER)
    d.text((34,356),sub2,font=fit(SEMI,sub2,23,485),fill=WHITE)
    base.convert("RGB").save(STORE/"feature-graphic-1024x500.png",optimize=True)

if __name__=="__main__":
    for i,s in enumerate(slides):
        make_slide(i,s)
    feature()
