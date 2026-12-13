"""Small GVP summit landforms over measured relief; never changes coastlines or remote ranges."""
import math
import numpy as np


def kind(primary):
    text=(primary or '').lower()
    if any(s in text for s in ('caldera','maar','ring','explosion')):return 'caldera'
    if 'shield' in text:return 'shield'
    if any(s in text for s in ('complex','compound','stratovolcano(es)')):return 'complex'
    if any(s in text for s in ('field','fissure','rows')):return 'field'
    if 'dome' in text:return 'dome'
    return 'stratocone'


def decorate(terrain,relief,land,lakes,inland,features):
    height,width=terrain.shape
    # Each site reads the same original DEM-derived surface, independent of catalog iteration.
    original=terrain.copy();result={};craters=[]
    for feature in features:
        p=feature['properties'];elevation=p.get('Elevation')
        if elevation is None or elevation<700:continue
        cx=int((p['Longitude']+180)/360*width)%width;cy=int((90-p['Latitude'])/180*height)
        if not 0<=cy<height or not land[cy,cx] or lakes[cy,cx] or relief[cy,cx]<100:continue
        number=int(p['Volcano_Number']);form=kind(p.get('Primary_Volcano_Type'))
        rng=np.random.default_rng(number)
        radius={'stratocone':15,'shield':23,'caldera':21,'complex':19,'field':20,'dome':14}[form]+int(rng.integers(0,4))
        core={'stratocone':6,'shield':7,'caldera':10,'complex':7,'field':6,'dome':5}[form]
        flat=core*.64;depth=float(rng.uniform(6,10));angle=float(rng.uniform(0,math.tau))
        elongation=float(rng.uniform(1,1.3));phase=float(rng.uniform(0,math.tau))
        neighborhood=[original[y,x%width] for y in range(max(0,cy-radius),min(height,cy+radius+1))
                      for x in range(cx-radius,cx+radius+1) if land[y,x%width] and not lakes[y,x%width]
                      and radius*.6<=math.hypot(x-cx,y-cy)<=radius]
        base=float(np.percentile(neighborhood,40)) if neighborhood else float(original[cy,cx])
        rise={'stratocone':24,'shield':14,'caldera':16,'complex':23,'field':12,'dome':22}[form]
        peak=min(152,max(float(original[cy,cx])+rise*.45,base+rise)+float(rng.uniform(-3,3)))
        floor=max(90,peak-depth);peak=max(peak,floor+depth)
        reach=math.ceil(radius*elongation)
        for yy in range(max(0,cy-reach),min(height,cy+reach+1)):
            for xx in range(cx-reach,cx+reach+1):
                x=xx%width
                if not land[yy,x] or lakes[yy,x]:continue
                dx=xx-cx;dz=yy-cy
                u=(dx*math.cos(angle)+dz*math.sin(angle))/elongation
                v=-dx*math.sin(angle)+dz*math.cos(angle)
                theta=math.atan2(v,u)
                distance=math.hypot(u,v)/(1+.09*math.sin(3*theta+phase)+.05*math.cos(5*theta-phase))
                if distance>=radius:continue
                rim=peak+2*math.sin(2*theta+phase)+math.sin(5*theta)
                if distance<=core:
                    t=max(0,(distance-flat)/(core-flat));t=t*t*(3-2*t)
                    shaped=floor+(rim-floor)*t
                else:
                    t=(radius-distance)/(radius-core)
                    shaped=base+(rim-base)*t**(1.6 if form in ('shield','field') else 1.15)
                    shaped=max(float(original[yy,x]),shaped)
                if form in ('complex','field'):
                    # Off-centre subsidiary rim and saddle, instead of another identical single peak.
                    satellite=math.hypot(u-radius*.48,v-radius*.16)
                    if satellite<core*.85:
                        q=satellite/(core*.85)
                        shaped=max(float(original[yy,x]),floor-3+6*math.sin(q*math.pi))
                # Keep the observed island/coast mask and grade into existing coastal relief.
                shaped=min(shaped,64+inland[yy,x]*5)
                if distance<=core:terrain[yy,x]=shaped
                else:terrain[yy,x]=max(float(terrain[yy,x]),shaped)
        result[number]=dict(kind=form,radius_blocks=round(radius*elongation*2),crater_radius_blocks=core*2,
                            floor_height=round(floor),rim_height=round(peak))
        active=isinstance(p.get('Last_Eruption_Year'),(float,int)) and p['Last_Eruption_Year']>=1900
        craters.append((active,cx,cy,core,flat,floor,peak,angle,elongation,phase))
    # A later neighbouring flank must not bury an already shaped crater. Finish the depressions
    # together, with active cores last, and never fill a lower natural coast/lake to achieve this.
    for active,cx,cy,core,flat,floor,peak,angle,elongation,phase in sorted(craters,key=lambda c:c[0]):
        reach=math.ceil(core*elongation*1.2)
        for yy in range(max(0,cy-reach),min(height,cy+reach+1)):
            for xx in range(cx-reach,cx+reach+1):
                x=xx%width
                if not land[yy,x] or lakes[yy,x]:continue
                u=((xx-cx)*math.cos(angle)+(yy-cy)*math.sin(angle))/elongation
                v=-(xx-cx)*math.sin(angle)+(yy-cy)*math.cos(angle);theta=math.atan2(v,u)
                d=math.hypot(u,v)/(1+.09*math.sin(3*theta+phase)+.05*math.cos(5*theta-phase))
                if d>core:continue
                t=max(0,(d-flat)/(core-flat));t=t*t*(3-2*t)
                target=floor+(peak-floor)*t
                terrain[yy,x]=min(float(terrain[yy,x]),target)
    return result
