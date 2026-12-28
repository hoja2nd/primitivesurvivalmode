"""Direct final-32px clay tablet: native template outline, established pottery palettes."""
from pixel_art.realistic_items import Pixel,UNFIRED_CLAY,FIRED

def tablet(fired=False,written=False):
    c=FIRED if fired else UNFIRED_CLAY
    p=Pixel(('Fired' if fired else 'Wet')+' clay tablet with '+('incised writing' if written else 'a blank writing field')+'. Native-template outer form, authored directly at final32px; shared unfired/fired pottery palette.')
    # Explicit final-resolution coordinates, not a resized/recolored template image.
    for a,b in [((8,2),(25,3)),((6,4),(27,25)),((8,26),(25,27)),((10,28),(19,29))]:p.poly([(a[0],a[1]),(b[0],a[1]),b,(a[0],b[1])],c[3])
    p.poly([(8,4),(24,4),(25,7),(24,22),(21,25),(9,24),(8,21)],c[4])
    p.poly([(9,5),(22,5),(24,7),(20,8),(10,8)],c[5])
    p.poly([(8,10),(10,9),(11,20),(9,23),(8,21)],c[3])
    p.poly([(24,10),(26,8),(26,24),(23,26),(10,26),(10,25),(22,24)],c[2])
    p.line([(8,2),(25,2),(27,4)],c[5]);p.line([(6,4),(6,24),(8,26)],c[4]);p.line([(27,5),(27,25),(25,27),(20,27)],c[1]);p.line([(10,29),(19,29)],c[1]);p.line([(11,28),(18,28)],c[2])
    p.line([(10,10),(11,9),(14,9)],c[5]);p.line([(21,21),(23,20),(24,18)],c[3]);p.dot(10,22,c[5])
    if written:
        # A restrained incised inscription; a real page is stored separately in native book content.
        for x,y,length in [(10,10,3),(15,10,2),(19,10,3),(11,14,2),(15,14,3),(20,14,2),(10,18,2),(14,18,3),(19,18,3),(12,22,3),(17,22,2)]:
            p.line([(x,y),(x+length,y)],c[1]);p.dot(x,y+1,c[2]);p.dot(x+length,y-1,c[5])
    p.pixel_source='scripts/pixel_art/records_2838.py'
    return p

def gold_tablet():
    from PIL import ImageDraw
    p=Pixel("Gold casting tablet with short incised strokes. The reader uses the separate piglin bitmap.")
    pen=ImageDraw.Draw(p.im)
    for x,y,w,h,r,c in [(4,2,23,28,3,'49301b'),(5,3,21,26,2,'94602b'),(5,3,21,24,2,'f9d377'),
                        (6,4,19,22,1,'c48a36'),(7,5,17,20,1,'dfa94a')]:
        pen.rounded_rectangle((x,y,x+w-1,y+h-1),r,fill='#'+c)
    for y,marks in [(8,[(9,13),(16,21)]),(12,[(9,16),(19,21)]),(16,[(9,12),(15,20)]),(20,[(9,17)])]:
        for x,e in marks:
            pen.line((x,y+1,e,y+1),'#ffdf85')
            pen.line((x,y,e,y),'#805122')
    p.pixel_source='scripts/pixel_art/records_2838.py'
    return p

def item_designs():
    return {name:tablet(fired,written) for name,fired,written in [('clay_tablet',False,False),('clay_tablet_written',False,True),('clay_tablet_fired',True,False),('clay_tablet_fired_written',True,True)]}


# Declared actual plank tones; shared native bookshelf frame traced at final16px.
WOOD_PALETTES={'oak': ['#67502c', '#7e6237', '#967441', '#9f844d', '#af8f55', '#b8945f', '#c29d62'], 'spruce': ['#553a1f', '#5a4424', '#614b2e', '#70522e', '#7a5a34', '#82613a', '#886539'], 'birch': ['#9e8b61', '#a59467', '#ae9f76', '#b8a875', '#c8b77a', '#d7c185', '#d7cb8d'], 'jungle': ['#68462f', '#785437', '#976a44', '#9f714a', '#aa7954', '#b88764', '#bf8e6b'], 'acacia': ['#884728', '#8f4c2a', '#99502b', '#a05630', '#ad5d32', '#ba6337', '#c26d3f'], 'dark_oak': ['#291a0c', '#301e0e', '#3a2411', '#3e2912', '#492f17', '#4f3218', '#53381a'], 'mangrove': ['#5d1c1e', '#642423', '#6f2a2d', '#753136', '#773934', '#7f4234', '#8b4d3a'], 'cherry': ['#cd8580', '#dd9d97', '#e1a8a1', '#e6b3ad', '#e7bab4', '#e7c2bb', '#e7cac5'], 'pale_oak': ['#c0b2b2', '#c7b8b8', '#d2c6c7', '#ddcecd', '#e7e3e1', '#faefee', '#fffbf8'], 'poplar': ['#766665', '#7e6f6c', '#877974', '#91857b', '#9c9086', '#a79b8c', '#aaa191'], 'bamboo': ['#907e3a', '#b7ab49', '#bba84c', '#c2b54e', '#d3bb50', '#e3cc6a', '#efd97e'], 'crimson': ['#3f1e2d', '#442131', '#4b2737', '#5c3042', '#6a344b', '#7e3a56', '#863e5a'], 'warped': ['#113835', '#1e4340', '#1f5752', '#2e5f51', '#287067', '#398382', '#3a8e8c'], 'pine': ['#99602c', '#b97e40', '#c28a47', '#c68f49', '#dfad5e', '#e3b164', '#eaba6b'], 'willow': ['#af9e89', '#b6a68f', '#c0b29e', '#cabba1', '#d7cdad', '#e8d8b9', '#ebe3c2'], 'yew': ['#936944', '#9a7048', '#a37750', '#ac7f52', '#ba8a56', '#c8925e', '#cc9c66']}
# The boards and two shelf frames share the timber tones of their cut log ends.
WOOD_PALETTES.update({
    'tea': ['#827451','#93825d','#a2906e','#b09d76','#c2b08a','#d3c59e','#e2d6b4'],
    'coca': ['#75452e','#8d5338','#a46c4c','#b47a55','#c78e66','#d49e76','#e5b689'],
})
FRONT_ROWS=['AAA88AAAAA777887', '7000000000000005', '9012222222222205', '8023342333423326', '8023340333403326', '8023320333203326', '5023320333203325', '98899AAA99988777', '8866777887776666', '6000000000000005', 'A012222222222206', 'A023342333423328', '8023340333403328', '8023320333203328', '7023320333203326', '899AAA9889999688']

def block_designs():
    result={}
    for wood,tones in WOOD_PALETTES.items():
        p=Pixel("Native six-bay bookshelf front, same frame traced at final16px; "+wood+" plank palette. Other faces use actual planks.",16)
        colors=["#19130a","#1d170d","#271e11","#41311a"]+tones
        for y,row in enumerate(FRONT_ROWS):
            for x,symbol in enumerate(row):p.dot(x,y,colors[int(symbol,16)])
        p.pixel_source="scripts/pixel_art/records_2838.py"
        result[wood+"_record_shelf_front"]=p
    return result
