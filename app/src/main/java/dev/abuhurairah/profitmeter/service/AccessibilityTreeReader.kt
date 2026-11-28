package dev.abuhurairah.profitmeter.service

import android.view.accessibility.AccessibilityNodeInfo
import dev.abuhurairah.profitmeter.parse.InDriveIds
import dev.abuhurairah.profitmeter.parse.UiNode

/**
 * Copies the inDrive screen into [UiNode]s.
 * Privacy: the TEXT of a view is read only if its id is in [InDriveIds.TEXT_IDS]
 * (fare, pickup distance, accept button, and the two addresses used only to tell rides apart).
 * Passenger names, ratings, photos and all other text are never read.
 */
object AccessibilityTreeReader {
    private const val MAX_NODES = 2000
    private const val MAX_DEPTH = 60

    fun read(root: AccessibilityNodeInfo): UiNode {
        val budget = intArrayOf(MAX_NODES)
        return readNode(root, 0, budget)
    }

    private fun readNode(node: AccessibilityNodeInfo, depth: Int, budget: IntArray): UiNode {
        budget[0]--
        val id = node.viewIdResourceName?.substringAfterLast('/')
        val text = if (id != null && id in InDriveIds.TEXT_IDS) node.text?.toString() else null
        val kids = ArrayList<UiNode>()
        if (depth < MAX_DEPTH) {
            for (i in 0 until node.childCount) {
                if (budget[0] <= 0) break
                val child = node.getChild(i) ?: continue
                kids += readNode(child, depth + 1, budget)
            }
        }
        return UiNode(id, text, kids)
    }
}
