package com.example.data

import com.example.model.ImageItem
import com.example.model.PageContent
import com.example.model.PaperPresets
import com.example.model.PenStyle
import com.example.model.ShapeItem
import com.example.model.ShapeKind
import com.example.model.StrokeItem
import com.example.model.StrokePoint
import com.example.model.TextBoxItem
import org.json.JSONArray
import org.json.JSONObject

object PageContentSerializer {

    fun encodeStrokes(strokes: List<StrokeItem>): String {
        val arr = JSONArray()
        for (s in strokes) {
            val obj = JSONObject()
            obj.put("id", s.id)
            obj.put("hl", s.isHighlighter)
            obj.put("st", s.penStyle.name)
            obj.put("c", s.colorHex)
            obj.put("w", s.strokeWidth.toDouble())
            obj.put("a", s.alpha.toDouble())
            val pts = JSONArray()
            for (p in s.points) {
                pts.put(p.x.toDouble())
                pts.put(p.y.toDouble())
                pts.put(p.pressure.toDouble())
            }
            obj.put("p", pts)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeStrokes(json: String): List<StrokeItem> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                val ptsArr = obj.optJSONArray("p") ?: JSONArray()
                val pts = ArrayList<StrokePoint>(ptsArr.length() / 3)
                var j = 0
                while (j + 2 < ptsArr.length()) {
                    pts.add(
                        StrokePoint(
                            x = ptsArr.optDouble(j, 0.0).toFloat(),
                            y = ptsArr.optDouble(j + 1, 0.0).toFloat(),
                            pressure = ptsArr.optDouble(j + 2, 1.0).toFloat()
                        )
                    )
                    j += 3
                }
                val styleName = obj.optString("st", PenStyle.FOUNTAIN.name)
                val style = PenStyle.entries.firstOrNull { it.name == styleName } ?: PenStyle.FOUNTAIN
                StrokeItem(
                    id = obj.optString("id"),
                    isHighlighter = obj.optBoolean("hl", false),
                    penStyle = style,
                    colorHex = obj.optLong("c", PaperPresets.DEFAULT_WHITE_PEN),
                    strokeWidth = obj.optDouble("w", 5.0).toFloat(),
                    alpha = obj.optDouble("a", 1.0).toFloat(),
                    points = pts
                )
            }
        }.getOrDefault(emptyList())
    }

    fun encodeShapes(shapes: List<ShapeItem>): String {
        val arr = JSONArray()
        for (sh in shapes) {
            val obj = JSONObject()
            obj.put("id", sh.id)
            obj.put("k", sh.kind.name)
            obj.put("sx", sh.startX.toDouble())
            obj.put("sy", sh.startY.toDouble())
            obj.put("ex", sh.endX.toDouble())
            obj.put("ey", sh.endY.toDouble())
            obj.put("c", sh.colorHex)
            obj.put("w", sh.strokeWidth.toDouble())
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeShapes(json: String): List<ShapeItem> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                val kindName = obj.optString("k", ShapeKind.RECTANGLE.name)
                val kind = ShapeKind.entries.firstOrNull { it.name == kindName } ?: ShapeKind.RECTANGLE
                ShapeItem(
                    id = obj.optString("id"),
                    kind = kind,
                    startX = obj.optDouble("sx", 0.0).toFloat(),
                    startY = obj.optDouble("sy", 0.0).toFloat(),
                    endX = obj.optDouble("ex", 0.0).toFloat(),
                    endY = obj.optDouble("ey", 0.0).toFloat(),
                    colorHex = obj.optLong("c", PaperPresets.DEFAULT_WHITE_PEN),
                    strokeWidth = obj.optDouble("w", 5.0).toFloat()
                )
            }
        }.getOrDefault(emptyList())
    }

    fun encodeTexts(texts: List<TextBoxItem>): String {
        val arr = JSONArray()
        for (t in texts) {
            val obj = JSONObject()
            obj.put("id", t.id)
            obj.put("t", t.text)
            obj.put("x", t.x.toDouble())
            obj.put("y", t.y.toDouble())
            obj.put("w", t.width.toDouble())
            obj.put("fs", t.fontSize.toDouble())
            obj.put("c", t.colorHex)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeTexts(json: String): List<TextBoxItem> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                TextBoxItem(
                    id = obj.optString("id"),
                    text = obj.optString("t", ""),
                    x = obj.optDouble("x", 0.0).toFloat(),
                    y = obj.optDouble("y", 0.0).toFloat(),
                    width = obj.optDouble("w", 360.0).toFloat(),
                    fontSize = obj.optDouble("fs", 28.0).toFloat(),
                    colorHex = obj.optLong("c", PaperPresets.DEFAULT_WHITE_PEN)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun encodeImages(images: List<ImageItem>): String {
        val arr = JSONArray()
        for (img in images) {
            val obj = JSONObject()
            obj.put("id", img.id)
            obj.put("fp", img.filePath)
            obj.put("x", img.x.toDouble())
            obj.put("y", img.y.toDouble())
            obj.put("w", img.width.toDouble())
            obj.put("h", img.height.toDouble())
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeImages(json: String): List<ImageItem> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                ImageItem(
                    id = obj.optString("id"),
                    filePath = obj.optString("fp", ""),
                    x = obj.optDouble("x", 0.0).toFloat(),
                    y = obj.optDouble("y", 0.0).toFloat(),
                    width = obj.optDouble("w", 300.0).toFloat(),
                    height = obj.optDouble("h", 300.0).toFloat()
                )
            }
        }.getOrDefault(emptyList())
    }

    fun decodePageContent(
        strokesJson: String,
        shapesJson: String,
        textsJson: String,
        imagesJson: String
    ): PageContent = PageContent(
        strokes = decodeStrokes(strokesJson),
        shapes = decodeShapes(shapesJson),
        texts = decodeTexts(textsJson),
        images = decodeImages(imagesJson)
    )
}
