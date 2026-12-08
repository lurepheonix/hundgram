package desu.inugram.ui.settings

import desu.inugram.helpers.InuUtils
import desu.inugram.helpers.chat.MessageFiltersHelper
import desu.inugram.ui.showInputDialog
import org.telegram.messenger.LocaleController
import org.telegram.messenger.R
import org.telegram.ui.Components.ItemOptions
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import android.view.View

class MessageFiltersActivity : SettingsPageActivity() {
    override fun getTitle(): CharSequence = LocaleController.getString(R.string.InuMessageFilters)

    private fun filters() = MessageFiltersHelper.getFilters(currentAccount)

    override fun onResume() {
        super.onResume()
        listView?.adapter?.update(true)
    }

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        items.add(UItem.asShadow(LocaleController.getString(R.string.InuMessageFiltersFullInfo)))
        val all = filters()
        if (all.isEmpty()) {
            items.add(UItem.asHeader(LocaleController.getString(R.string.InuMessageFiltersEmpty)))
        } else {
            for ((i, f) in all.withIndex()) {
                items.add(mkSplitCheckItem(FILTER_BASE + i, rowTitle(f), rowAction(f), f.enabled))
            }
        }
        items.add(UItem.asShadow(null))
        items.add(
            UItem.asButton(
                BUTTON_ADD,
                R.drawable.msg_add,
                LocaleController.getString(R.string.InuMessageFilterAdd),
            )
        )
        items.add(UItem.asShadow(null))
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        when {
            item.id == BUTTON_ADD -> showInputDialog(
                this,
                LocaleController.getString(R.string.InuMessageFilterAdd),
                LocaleController.getString(R.string.InuMessageFilterNameHint),
                selectAll = true,
            ) { text ->
                if (text.isEmpty()) return@showInputDialog false
                val filter = MessageFiltersHelper.MessageFilter(name = text)
                MessageFiltersHelper.addFilter(currentAccount, filter)
                listView.adapter.update(true)
                presentFragment(MessageFilterEditActivity(filter.id))
                true
            }

            item.id >= FILTER_BASE -> {
                val f = filters().getOrNull(item.id - FILTER_BASE) ?: return
                if (isSplitSwitchClick(view, x)) {
                    f.enabled = !f.enabled
                    (view as? SettingButtonCell)?.isChecked = f.enabled
                    MessageFiltersHelper.updateFilter(currentAccount, f)
                } else {
                    presentFragment(MessageFilterEditActivity(f.id))
                }
            }
        }
    }

    override fun onLongClick(item: UItem, view: View, position: Int, x: Float, y: Float): Boolean {
        val f = filters().getOrNull(item.id - FILTER_BASE) ?: return false
        ItemOptions.makeOptions(this, view)
            .setScrimViewBackground(listView.getClipBackground(view))
            .setLongPressSelectionEnabled(false)
            .add(R.drawable.msg_delete, LocaleController.getString(R.string.Delete)) {
                MessageFiltersHelper.removeFilter(currentAccount, f.id)
                listView.adapter.update(true)
            }.show()
        return true
    }

    private fun rowScope(f: MessageFiltersHelper.MessageFilter): String? {
        MessageFiltersHelper.describeTokens(currentAccount, f.chats)?.let { return it }
        MessageFiltersHelper.describeTokens(currentAccount, f.senders)?.let { return it }
        return null
    }

    private fun rowTitle(f: MessageFiltersHelper.MessageFilter): String =
        f.name.ifEmpty { LocaleController.getString(R.string.InuMessageFilters) }

    private fun rowAction(f: MessageFiltersHelper.MessageFilter): String {
        if (!f.enabled) {
            val scope = rowScope(f) ?: LocaleController.getString(R.string.InuMessageFilterAny)
            return "$scope · ${LocaleController.getString(R.string.InuBlockedMessagesModeOff)}"
        }
        val action = LocaleController.getString(
            if (f.action == MessageFiltersHelper.ACTION_HIDE) R.string.InuBlockedMessagesModeHide
            else R.string.InuBlockedMessagesModeSpoiler
        )
        val scope = rowScope(f)
            ?: if (f.types.isEmpty()) LocaleController.getString(R.string.InuMessageFilterAny)
            else LocaleController.formatString(R.string.InuMessageFilterTypesCount, f.types.size)
        return "$scope · $action"
    }

    companion object {
        private val BUTTON_ADD = InuUtils.generateId()
        private const val FILTER_BASE = 10000
    }
}
