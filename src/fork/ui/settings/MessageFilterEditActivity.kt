package desu.inugram.ui.settings

import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import desu.inugram.helpers.InuUtils
import desu.inugram.helpers.chat.MessageFiltersHelper
import desu.inugram.ui.showInputDialog
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.LocaleController
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Cells.TextCheckCell
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import org.telegram.ui.GroupCreateActivity

class MessageFilterEditActivity(private val filterId: String) : SettingsPageActivity() {
    private var filter: MessageFiltersHelper.MessageFilter? = null

    override fun getTitle(): CharSequence =
        filter?.name?.ifEmpty { null } ?: LocaleController.getString(R.string.InuMessageFilters)

    override fun onResume() {
        super.onResume()
        filter = MessageFiltersHelper.getFilter(currentAccount, filterId)
        if (filter == null) {
            finishFragment()
            return
        }
        listView?.adapter?.update(true)
    }

    private fun current(): MessageFiltersHelper.MessageFilter? {
        if (filter == null) filter = MessageFiltersHelper.getFilter(currentAccount, filterId)
        return filter
    }

    private fun save() {
        val f = filter ?: return
        MessageFiltersHelper.updateFilter(currentAccount, f)
    }

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        val f = current() ?: return
        items.add(
            UItem.asButton(
                BUTTON_NAME,
                LocaleController.getString(R.string.InuMessageFilterName),
                f.name.ifEmpty { LocaleController.getString(R.string.InuMessageFilterNameHint) },
            )
        )
        items.add(
            UItem.asCheck(
                TOGGLE_ENABLED,
                LocaleController.getString(R.string.InuMessageFilterEnabled),
            ).setChecked(f.enabled)
        )
        items.add(
            UItem.asButton(
                BUTTON_ACTION,
                LocaleController.getString(R.string.InuMessageFilterAction),
                if (f.action == MessageFiltersHelper.ACTION_HIDE) {
                    LocaleController.getString(R.string.InuBlockedMessagesModeHide)
                } else {
                    LocaleController.getString(R.string.InuBlockedMessagesModeSpoiler)
                },
            )
        )
        items.add(UItem.asShadow(null))

        items.add(UItem.asHeader(LocaleController.getString(R.string.InuMessageFilterChats)))
        items.add(
            UItem.asButton(
                BUTTON_CHATS_EDIT,
                LocaleController.getString(R.string.InuMessageFilterEditList),
                MessageFiltersHelper.describeTokens(currentAccount, f.chats)
                    ?: LocaleController.getString(R.string.InuMessageFilterAny),
            )
        )
        items.add(
            UItem.asButton(
                BUTTON_CHATS_PICK,
                LocaleController.getString(R.string.InuMessageFilterPick),
            )
        )
        items.add(UItem.asShadow(LocaleController.getString(R.string.InuMessageFilterChatsInfo)))

        items.add(UItem.asHeader(LocaleController.getString(R.string.InuMessageFilterSenders)))
        items.add(
            UItem.asButton(
                BUTTON_SENDERS_EDIT,
                LocaleController.getString(R.string.InuMessageFilterEditList),
                MessageFiltersHelper.describeTokens(currentAccount, f.senders)
                    ?: LocaleController.getString(R.string.InuMessageFilterAny),
            )
        )
        items.add(
            UItem.asButton(
                BUTTON_SENDERS_PICK,
                LocaleController.getString(R.string.InuMessageFilterPick),
            )
        )
        items.add(UItem.asShadow(LocaleController.getString(R.string.InuMessageFilterSendersInfo)))

        items.add(UItem.asHeader(LocaleController.getString(R.string.InuMessageFilterTypes)))
        for ((i, row) in TYPE_ROWS.withIndex()) {
            items.add(
                UItem.asCheck(TYPE_BASE + i, LocaleController.getString(row.second))
                    .setChecked(row.first in f.types)
            )
        }
        items.add(UItem.asShadow(LocaleController.getString(R.string.InuMessageFilterTypesInfo)))

        items.add(
            UItem.asButton(
                BUTTON_DELETE,
                R.drawable.msg_delete,
                LocaleController.getString(R.string.InuMessageFilterDelete),
            ).red()
        )
        items.add(UItem.asShadow(null))
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        val f = current() ?: return
        when {
            item.id == BUTTON_NAME -> showInputDialog(
                this,
                LocaleController.getString(R.string.InuMessageFilterName),
                LocaleController.getString(R.string.InuMessageFilterNameHint),
                f.name,
                selectAll = true,
            ) { text ->
                if (text.isEmpty()) return@showInputDialog false
                f.name = text
                save()
                listView.adapter.update(true)
                true
            }

            item.id == TOGGLE_ENABLED -> {
                f.enabled = !f.enabled
                (view as? TextCheckCell)?.setChecked(f.enabled)
                save()
            }

            item.id == BUTTON_ACTION -> RadioItemOptions.show(
                this, view,
                listOf(
                    LocaleController.getString(R.string.InuBlockedMessagesModeSpoiler),
                    LocaleController.getString(R.string.InuBlockedMessagesModeHide),
                ),
                if (f.action == MessageFiltersHelper.ACTION_HIDE) 1 else 0,
            ) { which ->
                f.action = if (which == 1) MessageFiltersHelper.ACTION_HIDE else MessageFiltersHelper.ACTION_SPOILER
                save()
                listView.adapter.update(true)
            }

            item.id == BUTTON_CHATS_EDIT -> showTokensDialog(
                LocaleController.getString(R.string.InuMessageFilterChats),
                f.chats,
            ) {
                f.chats.clear()
                f.chats.addAll(it)
                save()
                listView.adapter.update(true)
            }

            item.id == BUTTON_CHATS_PICK -> pickPeers(f.chats) {
                f.chats.clear()
                f.chats.addAll(it)
                save()
                listView.adapter.update(true)
            }

            item.id == BUTTON_SENDERS_EDIT -> showTokensDialog(
                LocaleController.getString(R.string.InuMessageFilterSenders),
                f.senders,
            ) {
                f.senders.clear()
                f.senders.addAll(it)
                save()
                listView.adapter.update(true)
            }

            item.id == BUTTON_SENDERS_PICK -> pickPeers(f.senders) {
                f.senders.clear()
                f.senders.addAll(it)
                save()
                listView.adapter.update(true)
            }

            item.id == BUTTON_DELETE -> showDialog(
                AlertDialog.Builder(context)
                    .setTitle(LocaleController.getString(R.string.InuMessageFilterDelete))
                    .setMessage(LocaleController.getString(R.string.InuMessageFilterDeleteConfirm))
                    .setPositiveButton(LocaleController.getString(R.string.OK)) { _, _ ->
                        MessageFiltersHelper.removeFilter(currentAccount, f.id)
                        finishFragment()
                    }
                    .setNegativeButton(LocaleController.getString(R.string.Cancel), null)
                    .create()
            )

            item.id >= TYPE_BASE -> {
                val row = TYPE_ROWS.getOrNull(item.id - TYPE_BASE) ?: return
                if (row.first in f.types) f.types.remove(row.first) else f.types.add(row.first)
                (view as? TextCheckCell)?.setChecked(row.first in f.types)
                save()
            }
        }
    }

    private fun showTokensDialog(title: CharSequence, current: Set<String>, onSave: (Set<String>) -> Unit) {
        val ctx = context ?: return
        val input = EditText(ctx).apply {
            setTextColor(Theme.getColor(Theme.key_dialogTextBlack))
            setHintTextColor(Theme.getColor(Theme.key_dialogTextHint))
            hint = LocaleController.getString(R.string.InuMessageFilterTokensHint)
            setText(current.joinToString("\n"))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minLines = 3
            gravity = Gravity.TOP or Gravity.LEFT
            textSize = 16f
            isSingleLine = false
        }
        val container = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(8), dp(24), 0)
            addView(input, LinearLayout.LayoutParams(-1, -2))
        }
        showDialog(
            AlertDialog.Builder(ctx)
                .setTitle(title)
                .setView(container)
                .setPositiveButton(LocaleController.getString(R.string.OK)) { _, _ ->
                    val tokens = input.text.toString()
                        .splitToSequence(',', '\n')
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .toCollection(LinkedHashSet())
                    onSave(tokens)
                }
                .setNegativeButton(LocaleController.getString(R.string.Cancel), null)
                .create()
        )
    }

    private fun pickPeers(preselect: Set<String>, onPick: (Set<String>) -> Unit) {
        val args = Bundle().apply {
            putBoolean("isNeverShare", true)
            putInt("chatAddType", 2)
            putBoolean("inu_allowChannels", true)
        }
        val fragment = GroupCreateActivity(args)
        fragment.select(ArrayList(preselect.mapNotNull { it.toLongOrNull() }), false, false)
        fragment.setDelegate { _, _, ids ->
            val kept = preselect.filter { it.toLongOrNull() == null }
            onPick((kept + ids.map(Long::toString)).toSet())
        }
        presentFragment(fragment)
    }

    private fun dp(value: Int) = AndroidUtilities.dp(value.toFloat())

    companion object {
        private val BUTTON_NAME = InuUtils.generateId()
        private val TOGGLE_ENABLED = InuUtils.generateId()
        private val BUTTON_ACTION = InuUtils.generateId()
        private val BUTTON_CHATS_EDIT = InuUtils.generateId()
        private val BUTTON_CHATS_PICK = InuUtils.generateId()
        private val BUTTON_SENDERS_EDIT = InuUtils.generateId()
        private val BUTTON_SENDERS_PICK = InuUtils.generateId()
        private val BUTTON_DELETE = InuUtils.generateId()
        private const val TYPE_BASE = 10000

        private val TYPE_ROWS = listOf(
            MessageFiltersHelper.TYPE_TEXT to R.string.InuMessageFilterTypeText,
            MessageFiltersHelper.TYPE_PHOTO to R.string.InuSearchFilterPhotos,
            MessageFiltersHelper.TYPE_VIDEO to R.string.InuSearchFilterVideos,
            MessageFiltersHelper.TYPE_GIF to R.string.InuSearchFilterGifs,
            MessageFiltersHelper.TYPE_VOICE to R.string.InuSearchFilterVoice,
            MessageFiltersHelper.TYPE_ROUND to R.string.InuSearchFilterRound,
            MessageFiltersHelper.TYPE_MUSIC to R.string.InuSearchFilterMusic,
            MessageFiltersHelper.TYPE_FILE to R.string.InuSearchFilterFiles,
            MessageFiltersHelper.TYPE_STICKER to R.string.InuMessageFilterTypeSticker,
            MessageFiltersHelper.TYPE_POLL to R.string.InuSearchFilterPoll,
            MessageFiltersHelper.TYPE_GEO to R.string.InuSearchFilterGeo,
            MessageFiltersHelper.TYPE_FWD_ANY to R.string.InuMessageFilterTypeForwardAny,
            MessageFiltersHelper.TYPE_FWD_CHANNEL to R.string.InuMessageFilterTypeForwardChannel,
        )
    }
}
