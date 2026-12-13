"""Smaller specimens on native32px canvases, with explicit one-pixel contours."""
from pixel_art.realistic_items import Pixel


def finish(p, outline, color):
    p.line(outline+[outline[0]],color,1)
    p.outline_points=outline
    p.outline_color=color
    p.pixel_source='scripts/pixel_art/gems_2814.py'
    p.note+=' Smaller native-coordinate specimen; a single one-pixel coloured contour defines its edge.'
    return p


def ruby():
    p=Pixel('Rough ruby: carmine corundum barrel, broken cap, narrow side planes and internal cleavage.')
    rim=[(11,5),(19,5),(24,9),(25,21),(22,26),(15,28),(8,25),(6,20),(6,12),(9,7)]
    p.poly(rim,'#a32d48');p.poly([(8,11),(12,7),(19,7),(22,10),(18,13),(11,12)],'#c3445c')
    p.poly([(20,13),(24,10),(24,21),(21,25),(17,26),(19,22)],'#7c1d34')
    p.poly([(8,13),(12,14),(19,13),(19,20),(15,24),(9,22)],'#b83b55')
    p.poly([(9,11),(12,9),(18,9),(21,10),(17,12),(12,11)],'#dd6c7c')
    p.line([(9,13),(13,14),(18,13),(21,11)],'#ee9d9e');p.line([(10,17),(13,18),(17,17)],'#7c1d34')
    p.line([(11,18),(14,19),(17,18)],'#dd6c7c');p.line([(13,15),(16,14),(18,15)],'#ee9d9e')
    p.line([(9,21),(13,23),(17,22),(19,20)],'#dd6c7c');p.line([(12,8),(16,7),(18,8)],'#f5c5b6')
    p.line([(22,16),(22,20),(20,23)],'#c3445c');p.line([(8,15),(8,19)],'#ee9d9e')
    p.dot(18,19,'#f5c5b6');p.dot(14,25,'#c3445c')
    return finish(p,rim,'#652334')


def sapphire():
    p=Pixel('Sapphire: asymmetrical cobalt corundum, oblique termination and stepped blue cleavage.')
    rim=[(10,9),(18,4),(22,7),(25,13),(24,23),(19,28),(11,26),(6,21),(6,15)]
    p.poly(rim,'#2d58ad');p.poly([(8,14),(12,10),(18,6),(20,8),(16,13),(10,17)],'#416fc7')
    p.poly([(20,9),(23,13),(23,22),(20,25),(19,23),(21,18)],'#204181')
    p.poly([(11,17),(17,13),(21,14),(20,21),(16,25),(11,23)],'#416fc7')
    p.line([(10,12),(15,8),(18,6)],'#a0b7e5');p.line([(11,16),(16,14),(19,15)],'#6592dc')
    p.line([(11,19),(15,17),(18,18)],'#93aedf');p.line([(13,23),(17,22),(20,20)],'#a0b7e5')
    p.line([(14,18),(15,20),(14,22)],'#204181');p.line([(15,18),(16,20),(15,22)],'#6592dc')
    p.line([(20,11),(22,13),(22,15)],'#d0d6e5');p.line([(8,18),(9,21)],'#6592dc')
    p.dot(17,23,'#d0d6e5');p.dot(13,12,'#93aedf')
    return finish(p,rim,'#254672')


def garnet():
    p=Pixel('Garnet: broad wine-red natural dodecahedral crystal, tawny fractured faces and dark inclusions.')
    rim=[(11,6),(20,6),(26,12),(27,19),(22,25),(14,27),(7,23),(4,15),(6,10)]
    p.poly(rim,'#83312d');p.poly([(7,11),(11,7),(19,7),(22,12),(17,16),(9,15)],'#aa6251')
    p.poly([(6,15),(10,17),(16,18),(15,25),(9,22)],'#602325')
    p.poly([(18,17),(24,13),(26,18),(21,24),(17,25)],'#602325')
    p.poly([(10,9),(16,8),(19,11),(16,13),(10,13),(8,11)],'#934538')
    p.line([(7,12),(10,15),(16,16),(22,12)],'#cb9177');p.line([(11,8),(15,7),(18,8)],'#dfb49a')
    p.line([(9,18),(10,21),(13,23)],'#aa6251');p.line([(19,21),(22,20),(24,17)],'#934538')
    p.line([(20,24),(23,21)],'#cb9177');p.line([(12,10),(14,11),(16,10)],'#cb9177')
    p.dot(10,19,'#dfb49a');p.dot(17,12,'#602325')
    return finish(p,rim,'#50302b')


def opal():
    p=Pixel('Opal: pale honey silica nodule, cream crust, green/turquoise/violet/amber play of colour beneath refracted planes.')
    rim=[(5,14),(9,10),(14,8),(17,5),(22,8),(25,11),(28,17),(26,23),(21,27),(13,28),(7,25),(3,20)]
    p.poly(rim,'#e1cfaa');p.poly([(6,15),(11,11),(17,8),(22,10),(25,16),(23,22),(18,26),(11,24),(6,20)],'#eee3c9')
    p.poly([(9,14),(14,11),(20,12),(19,16),(12,19),(7,17)],'#f9eed8')
    p.poly([(12,21),(19,18),(23,18),(21,23),(17,25),(11,24)],'#b3c8ba')
    p.poly([(16,12),(19,11),(21,12),(20,14),(18,15),(16,14)],'#6dde61')
    p.poly([(7,16),(10,14),(12,15),(10,18),(8,19),(6,18)],'#45d6cd')
    p.poly([(12,16),(15,14),(17,15),(15,18),(12,20),(11,18)],'#af7bef')
    p.poly([(9,21),(12,19),(14,20),(13,22),(11,24),(9,23)],'#ffae46')
    p.poly([(17,20),(21,17),(23,18),(21,21),(18,23),(16,22)],'#45d6cd')
    p.line([(19,20),(21,19),(21,20)],'#6dde61');p.line([(17,24),(19,23),(20,23)],'#af7bef')
    p.line([(8,15),(10,15)],'#fff5e2');p.line([(13,16),(15,15)],'#e2dbef')
    p.line([(18,12),(19,12)],'#c7d77a');p.line([(10,22),(12,21)],'#e4b761')
    p.line([(18,21),(19,20)],'#dce8d6');p.line([(23,13),(25,17),(24,20)],'#fff5e2')
    p.line([(8,24),(13,26),(18,26)],'#c9b086');p.line([(12,11),(14,10)],'#fff5e2')
    p.line([(17,8),(20,9),(22,10)],'#f9eed8');p.dot(22,15,'#ffae46')
    return finish(p,rim,'#9b8056')


def prism(violet):
    c=(['#70597d','#8f73a8','#a17bb4','#c8aed3','#e1d0e3','#f4ece5','#c3afd8'] if violet else ['#8c978b','#adb3a7','#d2d6c8','#e3e3d1','#faf4df','#fffbee','#cdd6c9'])
    p=Pixel('Amethyst single terminated column, pale fractured root and internal violet refraction.' if violet else 'Clear milky quartz column with warm broken root, thin refraction and visible internal fractures.')
    rim=[(10,13),(16,4),(18,5),(24,13),(24,24),(21,27),(12,28),(8,25),(8,16)]
    p.poly(rim,c[2]);p.poly([(10,13),(16,6),(14,14),(10,17)],c[3])
    p.poly([(16,6),(18,7),(22,13),(18,16),(15,14)],c[1])
    p.poly([(18,17),(23,14),(23,24),(20,26),(18,24)],c[1])
    p.poly([(10,18),(14,16),(17,18),(16,24),(11,25),(9,23)],c[3])
    p.poly([(10,24),(14,26),(17,25),(20,27),(12,27)],c[4])
    p.line([(11,13),(15,7)],c[5]);p.line([(15,11),(17,15),(17,23)],c[4])
    p.line([(11,18),(13,19),(15,18)],c[5]);p.line([(11,21),(13,20),(15,22)],c[6])
    p.line([(13,18),(14,20),(14,22)],c[1]);p.line([(14,18),(15,20)],c[5])
    p.line([(19,19),(21,18),(22,20)],c[3]);p.line([(12,26),(15,27),(17,26)],c[5])
    p.dot(20,23,c[5]);p.dot(11,23,c[1])
    return finish(p,rim,c[0])


def diamond():
    p=Pixel('Translucent rough diamond octahedron, opposed pyramids, clear warm-grey triangular refraction and fine internal fractures.')
    rim=[(16,4),(27,16),(25,19),(16,28),(6,19),(5,16)]
    p.poly(rim,'#c1c9bf');p.poly([(16,6),(17,16),(7,16)],'#e5e6d4')
    p.poly([(18,8),(25,16),(19,18),(18,15)],'#d5dbce')
    p.poly([(7,18),(16,20),(16,26)],'#d5dbce');p.poly([(19,20),(25,18),(18,26)],'#a9b5ae')
    p.poly([(13,16),(16,15),(20,17),(16,19)],'#fff9e9')
    p.line([(16,7),(17,12),(18,15)],'#fff9e9');p.line([(8,16),(13,17),(17,19),(24,17)],'#f2efda')
    p.line([(12,13),(14,11),(15,12)],'#a9b9b5');p.line([(10,19),(12,21),(14,20)],'#fff9e9')
    p.line([(18,21),(20,22),(22,20)],'#e5e6d4');p.line([(16,23),(16,26)],'#fff9e9')
    p.dot(21,14,'#fff9e9');p.dot(19,18,'#a9b9b5')
    return finish(p,rim,'#758c88')


def emerald():
    p=Pixel('Emerald: blunt hexagonal beryl, green translucent growth faces, fractured top and small pale inclusions.')
    rim=[(10,7),(18,5),(23,8),(25,12),(24,24),(20,27),(12,28),(7,24),(6,12)]
    p.poly(rim,'#318a5e');p.poly([(8,11),(11,8),(18,7),(22,9),(23,12),(18,14),(11,13)],'#49a975')
    p.poly([(19,16),(24,13),(23,23),(20,25),(19,24)],'#236a4c')
    p.poly([(10,15),(13,16),(13,24),(11,25),(9,22)],'#68bb8b')
    p.poly([(14,17),(17,16),(17,23),(14,25)],'#49a975')
    p.line([(9,11),(12,13),(18,14),(22,11)],'#bce3c3');p.line([(13,9),(16,10),(20,9)],'#95d0a8')
    p.line([(10,16),(10,21)],'#95d0a8');p.line([(12,17),(13,18)],'#e0efd8')
    p.line([(15,17),(16,20),(15,23)],'#236a4c');p.line([(17,18),(17,21)],'#95d0a8')
    p.line([(20,19),(22,18),(22,20)],'#68bb8b');p.line([(20,23),(21,22)],'#bce3c3')
    p.line([(10,25),(13,26),(17,26)],'#95d0a8');p.dot(14,23,'#e0efd8')
    return finish(p,rim,'#205a44')


def lapis():
    p=Pixel('Lapis lazuli: irregular ultramarine chunk with slender white calcite seams and separate pyrite specks.')
    rim=[(9,10),(15,6),(21,8),(23,12),(26,15),(28,22),(24,26),(17,28),(9,26),(4,22),(4,17),(6,14)]
    p.poly(rim,'#1c4191');p.poly([(7,15),(10,11),(15,8),(19,10),(17,15),(10,18),(6,18)],'#2957bb')
    p.poly([(14,19),(20,14),(24,17),(25,23),(20,25),(15,24)],'#142e64')
    p.poly([(6,21),(10,19),(13,22),(12,25),(8,24)],'#2957bb')
    p.line([(7,15),(10,17),(12,17),(15,20),(18,21),(21,24)],'#b8c6d5')
    p.line([(8,15),(10,16),(13,17),(15,19),(18,20),(22,23)],'#e0ded1')
    p.line([(16,10),(18,12),(19,15)],'#7699d5');p.line([(22,17),(24,20),(24,22)],'#4679cf')
    p.line([(9,12),(12,10),(14,9)],'#4679cf');p.line([(10,22),(11,24)],'#4679cf')
    for x,y in [(11,13),(16,16),(20,11),(22,21),(18,25),(8,23)]:
        p.dot(x,y,'#dbc383');p.dot(x+1,y,'#b2a06d')
    p.dot(11,13,'#f2dca5');p.dot(22,21,'#f2dca5')
    return finish(p,rim,'#233e76')


def item_designs():
    return dict(rough_ruby=ruby(),rough_sapphire=sapphire(),rough_garnet=garnet(),rough_opal=opal(),diamond=diamond(),emerald=emerald(),amethyst_shard=prism(True),quartz=prism(False),lapis_lazuli=lapis())
