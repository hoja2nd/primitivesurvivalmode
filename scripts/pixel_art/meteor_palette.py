"""Unetched equipment only. Raw ore and polished layers have independent colors."""
METAL=['#17191a','#252627','#343536','#45494b','#585e62','#737b80','#959fa4','#bdc3c7']
FINISH={
    '#494744':METAL[3], '#615c54':METAL[4], '#82786a':METAL[5],
    '#a59c8a':METAL[6], '#c6c1b2':METAL[7], '#503626':METAL[2], '#765039':METAL[3],
    '#49382b':'#393d40', '#251f1a':'#1e2022',
    '#302a23':'#282b2d', '#a99b78':'#919a9f', '#352a20':'#282c30',
    '#846748':'#626c71', '#b6a17a':'#9ba5aa', '#c6b58e':'#b0b9bd',
    '#512913':'#22262a', '#774021':'#353c41', '#aa5e30':'#525a5e', '#d78c50':'#737b80',
}

def rgba(hex_color):
    return (*bytes.fromhex(hex_color[1:]),255)

COLD={rgba(src):rgba(dst) for src,dst in FINISH.items()}


def unetched(surface):
    for y in range(surface.height):
        for x in range(surface.width):
            color=surface.getpixel((x,y))
            if color in COLD:
                surface.putpixel((x,y),COLD[color])
    return surface
