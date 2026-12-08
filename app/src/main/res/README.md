# M Download - launcher icon (final)

Variant 01 (white arrow + small white M above it) on the deep green ground.

- Ground: `#0A5C46`  (white on it = 7.98:1 contrast, vs 2.13:1 on the mint)
- Mark: white `#FFFFFF`

## Files (drop into `app/src/main/res/`)

```
res/drawable/ic_launcher_foreground.xml      adaptive foreground, 108dp, vector
res/drawable/ic_launcher_monochrome.xml      themed-icon layer (Android 13+)
res/values/ic_launcher_background.xml        <color name="ic_launcher_background">#0A5C46</color>
res/mipmap-anydpi-v26/ic_launcher.xml        adaptive icon
res/mipmap-anydpi-v26/ic_launcher_round.xml  adaptive icon (round)
res/mipmap-mdpi/ic_launcher.png              48x48
res/mipmap-hdpi/ic_launcher.png              72x72
res/mipmap-xhdpi/ic_launcher.png             96x96
res/mipmap-xxhdpi/ic_launcher.png            144x144
res/mipmap-xxxhdpi/ic_launcher.png           192x192
res/mipmap-*/ic_launcher_round.png           same sizes, circular
```

Manifest:

```xml
<application
    android:icon="@mipmap/ic_launcher"
    android:roundIcon="@mipmap/ic_launcher_round"
    ... >
```

## Geometry

1024x1024 canvas = 108dp. Safe circle: centre (512,512), r = 313 px (66dp).
Largest mark radius: 300.5 px, so it sits inside the safe zone with ~12 px to spare
and survives every mask shape (circle, squircle, rounded square, teardrop).

- Arrow: 422 px tall, 486 px wide at the head, stem 180 px wide, 16 px rounded stroke.
- M: 118 px tall, 150 px wide, 34 px stroke, 44 px above the arrow.

## Rebuilding

`build_final.py` regenerates everything from the numbers at the top of the file
(ground colour, arrow path, M geometry). Requires ImageMagick + Pillow + numpy.
