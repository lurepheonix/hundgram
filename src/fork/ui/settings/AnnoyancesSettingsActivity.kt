package desu.inugram.ui.settings

import android.view.View
import androidx.core.content.edit
import desu.inugram.InuConfig
import desu.inugram.SearchRegistry
import desu.inugram.helpers.InuUtils
import org.telegram.messenger.LocaleController
import org.telegram.messenger.MessagesController
import org.telegram.messenger.NotificationCenter
import org.telegram.messenger.R
import org.telegram.messenger.SharedConfig
import org.telegram.ui.Cells.TextCheckCell
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.Components.HintsController
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter

class AnnoyancesSettingsActivity : SettingsPageActivity() {

    private val storiesSection = ExpandableSection(
        LocaleController.getString(R.string.InuStories),
        sectionId = SECTION_STORIES,
    )

    private val aiFeaturesGroup = ExpandableBoolGroup(
        LocaleController.getString(R.string.InuHideAiFeatures),
        listOf(
            ExpandableBoolGroup.Option(R.string.InuHideAiEditor, InuConfig.HIDE_AI_EDITOR),
            ExpandableBoolGroup.Option(R.string.InuHideMessageSummary, InuConfig.HIDE_MESSAGE_SUMMARY),
            ExpandableBoolGroup.Option(R.string.InuHideIvSummary, InuConfig.HIDE_IV_SUMMARY),
            ExpandableBoolGroup.Option(R.string.InuHideAiRewriteMenu, InuConfig.HIDE_AI_REWRITE_MENU),
        ),
        sectionId = SECTION_HIDE_AI_FEATURES,
    )

    private val hideSuggestionsGroup = ExpandableBoolGroup(
        LocaleController.getString(R.string.InuHideSuggestions),
        listOf(
            ExpandableBoolGroup.Option(
                R.string.InuHideSuggestionBirthdaySetup,
                InuConfig.HIDE_SUGGESTION_BIRTHDAY_SETUP
            ),
            ExpandableBoolGroup.Option(
                R.string.InuHideSuggestionBirthdayContacts,
                InuConfig.HIDE_SUGGESTION_BIRTHDAY_CONTACTS
            ),
            ExpandableBoolGroup.Option(R.string.InuHideSuggestionPassword, InuConfig.HIDE_SUGGESTION_PASSWORD),
            ExpandableBoolGroup.Option(R.string.InuHideSuggestionPhone, InuConfig.HIDE_SUGGESTION_PHONE),
            ExpandableBoolGroup.Option(R.string.InuHideSuggestionPremium, InuConfig.HIDE_SUGGESTION_PREMIUM),
            ExpandableBoolGroup.Option(R.string.InuHideSuggestionCustom, InuConfig.HIDE_SUGGESTION_CUSTOM),
        ),
        sectionId = SECTION_HIDE_SUGGESTIONS,
    )

    override fun getTitle(): CharSequence = LocaleController.getString(R.string.InuAnnoyances)

    override fun onHighlightId(itemId: Int) {
        when (itemId) {
            TOGGLE_HIDE_STORIES,
            TOGGLE_SHOW_STORIES_IN_ARCHIVE,
            TOGGLE_SHOW_OWN_STORIES,
            TOGGLE_SHOW_AVATAR_RINGS,
            TOGGLE_HIDE_REPOST_TO_STORY,
            TOGGLE_DISABLE_OVERSCROLL_STORY -> storiesSection.expanded = true
        }
    }

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        storiesSection.addHeader(items) { listView.adapter.update(true) }
        if (storiesSection.expanded) {
            items.add(
                mkTwoLineCheckItem(
                    TOGGLE_HIDE_STORIES,
                    R.string.InuHideStories,
                    R.string.InuHideStoriesInfo,
                    InuConfig.HIDE_STORIES.value
                )
            )
            if (InuConfig.HIDE_STORIES.value) {
                items.add(
                    mkTwoLineCheckItem(
                        TOGGLE_SHOW_STORIES_IN_ARCHIVE,
                        R.string.InuShowStoriesInArchive,
                        R.string.InuShowStoriesInArchiveInfo,
                        InuConfig.SHOW_STORIES_IN_ARCHIVE.value
                    )
                )
                items.add(
                    mkTwoLineCheckItem(
                        TOGGLE_SHOW_OWN_STORIES,
                        R.string.InuShowOwnStories,
                        R.string.InuShowOwnStoriesInfo,
                        InuConfig.SHOW_OWN_STORIES.value
                    )
                )
                items.add(
                    mkTwoLineCheckItem(
                        TOGGLE_SHOW_AVATAR_RINGS,
                        R.string.InuShowAvatarRings,
                        R.string.InuShowAvatarRingsInfo,
                        InuConfig.SHOW_AVATAR_RINGS.value
                    )
                )
            }
            items.add(
                UItem.asCheck(
                    TOGGLE_HIDE_REPOST_TO_STORY,
                    LocaleController.getString(R.string.InuHideRepostToStory),
                ).setChecked(InuConfig.HIDE_REPOST_TO_STORY.value)
            )
            items.add(
                mkTwoLineCheckItem(
                    TOGGLE_DISABLE_OVERSCROLL_STORY,
                    R.string.InuDisableOverscrollStory,
                    R.string.InuDisableOverscrollStoryInfo,
                    InuConfig.DISABLE_OVERSCROLL_STORY.value
                )
            )
        }
        aiFeaturesGroup.addTo(items) { listView.adapter.update(true) }
        hideSuggestionsGroup.addTo(items) { listView.adapter.update(true) }
        items.add(
            UItem.asCheck(
                TOGGLE_HIDE_TRENDING_STICKERS,
                LocaleController.getString(R.string.InuHideTrendingStickers),
            ).setChecked(InuConfig.HIDE_TRENDING_STICKERS.value)
        )
        items.add(
            UItem.asCheck(
                TOGGLE_DISABLE_SENSITIVE,
                LocaleController.getString(R.string.InuDisableSensitive),
            ).setChecked(InuConfig.DISABLE_SENSITIVE.value)
        )
        items.add(
            UItem.asCheck(
                TOGGLE_DISABLE_CHAT_BACKGROUNDS,
                LocaleController.getString(R.string.InuDisableChatBackgrounds),
            ).setChecked(InuConfig.DISABLE_CHAT_BACKGROUNDS.value)
        )
        items.add(
            UItem.asCheck(
                TOGGLE_DISABLE_CHAT_THEMES,
                LocaleController.getString(R.string.InuDisableChatThemes),
            ).setChecked(InuConfig.DISABLE_CHAT_THEMES.value)
        )
        items.add(
            UItem.asCheck(
                TOGGLE_DISABLE_BG_PARALLAX,
                LocaleController.getString(R.string.InuDisableBgParallax),
            ).setChecked(InuConfig.DISABLE_BG_PARALLAX.value)
        )
        items.add(
            UItem.asCheck(
                TOGGLE_HIDE_PAID_REACTION_UPSELL,
                LocaleController.getString(R.string.InuHidePaidReactionUpsell),
            ).setChecked(InuConfig.HIDE_PAID_REACTION_UPSELL.value)
        )
        items.add(
            UItem.asCheck(
                TOGGLE_HIDE_HASHTAG_SUGGESTIONS,
                LocaleController.getString(R.string.InuHideHashtagSuggestions),
            ).setChecked(InuConfig.HIDE_HASHTAG_SUGGESTIONS.value)
        )
        items.add(
            UItem.asCheck(
                TOGGLE_HIDE_RICH_EDITOR_BUTTON,
                LocaleController.getString(R.string.InuHideRichEditorButton),
            ).setChecked(InuConfig.HIDE_RICH_EDITOR_BUTTON.value)
        )
        items.add(
            mkTwoLineCheckItem(
                TOGGLE_DISABLE_MOTION_PHOTOS,
                R.string.InuDisableMotionPhotos,
                R.string.InuDisableMotionPhotosInfo,
                InuConfig.DISABLE_MOTION_PHOTOS.value
            )
        )
        items.add(
            mkTwoLineCheckItem(
                TOGGLE_DISABLE_INTRO_STICKER,
                R.string.InuDisableIntroSticker,
                R.string.InuDisableIntroStickerInfo,
                InuConfig.DISABLE_INTRO_STICKER.value
            )
        )
        items.add(
            mkTwoLineCheckItem(
                TOGGLE_DISABLE_VOLUME_PLAY_VIDEO,
                R.string.InuDisableVolumePlayVideo,
                R.string.InuDisableVolumePlayVideoInfo,
                InuConfig.DISABLE_VOLUME_PLAY_VIDEO.value
            )
        )
        items.add(
            mkTwoLineCheckItem(
                TOGGLE_DISABLE_QUICK_SHARE,
                R.string.InuDisableQuickShare,
                R.string.InuDisableQuickShareInfo,
                InuConfig.DISABLE_QUICK_SHARE.value
            )
        )
        items.add(
            mkTwoLineCheckItem(
                TOGGLE_DISABLE_PROFILE_MUSIC_AUTOPLAY,
                R.string.InuDisableProfileMusicAutoplay,
                R.string.InuDisableProfileMusicAutoplayInfo,
                InuConfig.DISABLE_PROFILE_MUSIC_AUTOPLAY.value
            )
        )
        items.add(UItem.asShadow(null))

        items.add(
            UItem.asButton(
                BUTTON_CLEAR_HINTS,
                LocaleController.getString(R.string.InuClearHints),
            )
        )
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        if (storiesSection.handleHeaderClick(item) { listView.adapter.update(true) }) return
        if (aiFeaturesGroup.handleClick(item, view) { listView.adapter.update(true) }) return
        if (hideSuggestionsGroup.handleClick(item, view) { listView.adapter.update(true) }) return
        when (item.id) {
            TOGGLE_HIDE_STORIES -> {
                val new = InuConfig.HIDE_STORIES.toggle()
                (view as? SettingButtonCell)?.isChecked = new
                postNotificationForAllAccounts(NotificationCenter.storiesUpdated)
                listView.adapter.update(true)
            }

            TOGGLE_SHOW_STORIES_IN_ARCHIVE -> {
                val new = InuConfig.SHOW_STORIES_IN_ARCHIVE.toggle()
                (view as? SettingButtonCell)?.isChecked = new
                postNotificationForAllAccounts(NotificationCenter.storiesUpdated)
            }

            TOGGLE_SHOW_OWN_STORIES -> {
                val new = InuConfig.SHOW_OWN_STORIES.toggle()
                (view as? SettingButtonCell)?.isChecked = new
                postNotificationForAllAccounts(NotificationCenter.storiesUpdated)
            }

            TOGGLE_SHOW_AVATAR_RINGS -> {
                val new = InuConfig.SHOW_AVATAR_RINGS.toggle()
                (view as? SettingButtonCell)?.isChecked = new
                postNotificationForAllAccounts(NotificationCenter.storiesUpdated)
            }

            TOGGLE_HIDE_TRENDING_STICKERS -> {
                val new = InuConfig.HIDE_TRENDING_STICKERS.toggle()
                (view as? TextCheckCell)?.isChecked = new
            }

            TOGGLE_HIDE_REPOST_TO_STORY -> {
                val new = InuConfig.HIDE_REPOST_TO_STORY.toggle()
                (view as? TextCheckCell)?.isChecked = new
            }

            TOGGLE_DISABLE_OVERSCROLL_STORY -> {
                val new = InuConfig.DISABLE_OVERSCROLL_STORY.toggle()
                (view as? SettingButtonCell)?.isChecked = new
            }

            TOGGLE_DISABLE_SENSITIVE -> {
                val new = InuConfig.DISABLE_SENSITIVE.toggle()
                (view as? TextCheckCell)?.isChecked = new
            }

            TOGGLE_DISABLE_CHAT_BACKGROUNDS -> {
                val new = InuConfig.DISABLE_CHAT_BACKGROUNDS.toggle()
                (view as? TextCheckCell)?.isChecked = new
            }

            TOGGLE_DISABLE_CHAT_THEMES -> {
                val new = InuConfig.DISABLE_CHAT_THEMES.toggle()
                (view as? TextCheckCell)?.isChecked = new
            }

            TOGGLE_DISABLE_BG_PARALLAX -> {
                val new = InuConfig.DISABLE_BG_PARALLAX.toggle()
                (view as? TextCheckCell)?.isChecked = new
            }


            TOGGLE_HIDE_PAID_REACTION_UPSELL -> {
                val new = InuConfig.HIDE_PAID_REACTION_UPSELL.toggle()
                (view as? TextCheckCell)?.isChecked = new
            }

            TOGGLE_HIDE_HASHTAG_SUGGESTIONS -> {
                val new = InuConfig.HIDE_HASHTAG_SUGGESTIONS.toggle()
                (view as? TextCheckCell)?.isChecked = new
            }

            TOGGLE_HIDE_RICH_EDITOR_BUTTON -> {
                val new = InuConfig.HIDE_RICH_EDITOR_BUTTON.toggle()
                (view as? TextCheckCell)?.isChecked = new
            }

            TOGGLE_DISABLE_MOTION_PHOTOS -> {
                val new = InuConfig.DISABLE_MOTION_PHOTOS.toggle()
                (view as? SettingButtonCell)?.isChecked = new
            }

            TOGGLE_DISABLE_INTRO_STICKER -> {
                val new = InuConfig.DISABLE_INTRO_STICKER.toggle()
                (view as? SettingButtonCell)?.isChecked = new
            }

            TOGGLE_DISABLE_VOLUME_PLAY_VIDEO -> {
                val new = InuConfig.DISABLE_VOLUME_PLAY_VIDEO.toggle()
                (view as? SettingButtonCell)?.isChecked = new
            }

            TOGGLE_DISABLE_QUICK_SHARE -> {
                val new = InuConfig.DISABLE_QUICK_SHARE.toggle()
                (view as? SettingButtonCell)?.isChecked = new
            }

            TOGGLE_DISABLE_PROFILE_MUSIC_AUTOPLAY -> {
                val new = InuConfig.DISABLE_PROFILE_MUSIC_AUTOPLAY.toggle()
                (view as? SettingButtonCell)?.isChecked = new
            }

            BUTTON_CLEAR_HINTS -> {
                // holy fucking shit how is it so inconsistent
                SharedConfig.dayNightWallpaperSwitchHint = 99
                SharedConfig.increaseTextSelectionHintShowed()
                SharedConfig.increaseDayNightWallpaperSiwtchHint()
                SharedConfig.increaseScheduledOrNoSoundHintShowed()
                SharedConfig.increaseScheduledHintShowed()
                SharedConfig.incrementCallEncryptionHintDisplayed(99)
                SharedConfig.forwardingOptionsHintHintShowed()
                SharedConfig.setStickersReorderingHintUsed(true)
                SharedConfig.removeTextSelectionHint()
                SharedConfig.replyingOptionsHintHintShowed()
                SharedConfig.removeScheduledOrNoSoundHint()
                SharedConfig.removeScheduledHint()
                SharedConfig.removeLockRecordAudioVideoHint()
                SharedConfig.setStoriesReactionsLongPressHintUsed(true)
                SharedConfig.setStoriesIntroShown(true)
                SharedConfig.updateMessageSeenHintCount(0)
                SharedConfig.updateEmojiInteractionsHintCount(0)
                SharedConfig.updateDayNightThemeSwitchHintCount(0)
                SharedConfig.updateStealthModeSendMessageConfirm(0)
                MessagesController.getGlobalMainSettings().edit {
                    putInt("channelsuggesthint2", 99)
                    putInt("hidecallshint", 99)
                    putInt("savedsearchhint", 99)
                    putInt("savedhint", 99)
                    putInt("voicepausehint", 99)
                    putInt("aihintshown", 99)
                    putInt("voiceoncehint", 99)
                    putInt("viewoncehint", 99)
                    putInt("multistorieshint", 99)
                    putInt("taptostoryhighlighthint", 99)
                    putInt("searchpostsnew", 99)
                    putInt("storydualhint", 99)
                    putInt("storysvddualhint", 99)
                    putInt("storyhint2", 99)
                    putInt("proximityhint", 99)
                    putInt("transcribeButtonPressed", 99)
                    putInt("taptostorysoundhint", 99)
                    putInt("showchattagsinfo", 0)
                    putInt("speedhint", -15)
                    putBoolean("monetizationadshint", true)
                    putBoolean("groupEmojiPackHintShown", true)
                    putBoolean("seekSpeedHintShowed", true)
                    putBoolean("storyprvhint", true)
                    putBoolean("gifhint", true)
                    putBoolean("archivehint_l", true)
                    putBoolean("reminderhint", true)
                    putBoolean("bganimationhint", true)
                    putBoolean("themehint", true)
                    putBoolean("filterhint", true)
                    putBoolean("bizbothint", true)
                    putBoolean("privacyAlertShowed", true)
                    putBoolean("archivehint", false)
                    putBoolean("storyhint", false)
                    putBoolean("trimvoicehint", false)
                }
                HintsController.Hint.ChannelGiftHint.doNotShowAgain()
                HintsController.Hint.AccountSwitchHint.doNotShowAgain()
                HintsController.Hint.RoundHintChannel2.doNotShowAgain()
                HintsController.Hint.ChannelSuggestHint.doNotShowAgain()
                HintsController.Hint.GroupEmojiPackHintShown.doNotShowAgain()
                HintsController.Hint.RoundHint2.doNotShowAgain()
                InuConfig.VOICE_HINT_SHOWN.value = true;
                BulletinFactory.of(this)
                    .createSimpleBulletin(
                        R.raw.chats_infotip,
                        LocaleController.getString(R.string.InuClearHintsDone)
                    )
                    .show()
            }
        }
    }

    companion object {
        private val TOGGLE_HIDE_STORIES = InuUtils.generateId()
        private val TOGGLE_SHOW_STORIES_IN_ARCHIVE = InuUtils.generateId()
        private val TOGGLE_SHOW_OWN_STORIES = InuUtils.generateId()
        private val TOGGLE_SHOW_AVATAR_RINGS = InuUtils.generateId()
        private val TOGGLE_HIDE_TRENDING_STICKERS = InuUtils.generateId()
        private val TOGGLE_HIDE_REPOST_TO_STORY = InuUtils.generateId()
        private val TOGGLE_DISABLE_OVERSCROLL_STORY = InuUtils.generateId()
        private val TOGGLE_DISABLE_SENSITIVE = InuUtils.generateId()
        private val TOGGLE_DISABLE_CHAT_BACKGROUNDS = InuUtils.generateId()
        private val TOGGLE_DISABLE_CHAT_THEMES = InuUtils.generateId()
        private val TOGGLE_DISABLE_BG_PARALLAX = InuUtils.generateId()
        private val TOGGLE_HIDE_PAID_REACTION_UPSELL = InuUtils.generateId()
        private val TOGGLE_HIDE_HASHTAG_SUGGESTIONS = InuUtils.generateId()
        private val TOGGLE_HIDE_RICH_EDITOR_BUTTON = InuUtils.generateId()
        private val TOGGLE_DISABLE_MOTION_PHOTOS = InuUtils.generateId()
        private val TOGGLE_DISABLE_INTRO_STICKER = InuUtils.generateId()
        private val TOGGLE_DISABLE_VOLUME_PLAY_VIDEO = InuUtils.generateId()
        private val TOGGLE_DISABLE_QUICK_SHARE = InuUtils.generateId()
        private val TOGGLE_DISABLE_PROFILE_MUSIC_AUTOPLAY = InuUtils.generateId()
        private val BUTTON_CLEAR_HINTS = InuUtils.generateId()
        private val SECTION_STORIES = InuUtils.generateId()
        private val SECTION_HIDE_AI_FEATURES = InuUtils.generateId()
        private val SECTION_HIDE_SUGGESTIONS = InuUtils.generateId()

        @JvmField
        val PAGE = SearchRegistry.Page(
            slug = "annoyances",
            titleRes = R.string.InuAnnoyances,
            iconRes = R.drawable.menu_hide_gift,
            factory = ::AnnoyancesSettingsActivity,
            entries = listOf(
                SearchRegistry.Entry("hide-stories", R.string.InuHideStories, TOGGLE_HIDE_STORIES),
                SearchRegistry.Entry("show-stories-in-archive", R.string.InuShowStoriesInArchive, TOGGLE_SHOW_STORIES_IN_ARCHIVE),
                SearchRegistry.Entry("show-own-stories", R.string.InuShowOwnStories, TOGGLE_SHOW_OWN_STORIES),
                SearchRegistry.Entry("show-avatar-rings", R.string.InuShowAvatarRings, TOGGLE_SHOW_AVATAR_RINGS),
                SearchRegistry.Entry("hide-repost-to-story", R.string.InuHideRepostToStory, TOGGLE_HIDE_REPOST_TO_STORY),
                SearchRegistry.Entry("disable-overscroll-story", R.string.InuDisableOverscrollStory, TOGGLE_DISABLE_OVERSCROLL_STORY),
                SearchRegistry.Entry("hide-trending-stickers", R.string.InuHideTrendingStickers, TOGGLE_HIDE_TRENDING_STICKERS),
                SearchRegistry.Entry("disable-sensitive", R.string.InuDisableSensitive, TOGGLE_DISABLE_SENSITIVE),
                SearchRegistry.Entry("disable-chat-backgrounds", R.string.InuDisableChatBackgrounds, TOGGLE_DISABLE_CHAT_BACKGROUNDS),
                SearchRegistry.Entry("disable-chat-themes", R.string.InuDisableChatThemes, TOGGLE_DISABLE_CHAT_THEMES),
                SearchRegistry.Entry("disable-bg-parallax", R.string.InuDisableBgParallax, TOGGLE_DISABLE_BG_PARALLAX),
                SearchRegistry.Entry("hide-paid-reaction-upsell", R.string.InuHidePaidReactionUpsell, TOGGLE_HIDE_PAID_REACTION_UPSELL),
                SearchRegistry.Entry("hide-hashtag-suggestions", R.string.InuHideHashtagSuggestions, TOGGLE_HIDE_HASHTAG_SUGGESTIONS),
                SearchRegistry.Entry("hide-rich-editor-button", R.string.InuHideRichEditorButton, TOGGLE_HIDE_RICH_EDITOR_BUTTON),
                SearchRegistry.Entry("disable-motion-photos", R.string.InuDisableMotionPhotos, TOGGLE_DISABLE_MOTION_PHOTOS),
                SearchRegistry.Entry("disable-intro-sticker", R.string.InuDisableIntroSticker, TOGGLE_DISABLE_INTRO_STICKER),
                SearchRegistry.Entry("disable-volume-play-video", R.string.InuDisableVolumePlayVideo, TOGGLE_DISABLE_VOLUME_PLAY_VIDEO),
                SearchRegistry.Entry("disable-quick-share", R.string.InuDisableQuickShare, TOGGLE_DISABLE_QUICK_SHARE),
                SearchRegistry.Entry("disable-profile-music-autoplay", R.string.InuDisableProfileMusicAutoplay, TOGGLE_DISABLE_PROFILE_MUSIC_AUTOPLAY),
                SearchRegistry.Entry("clear-hints", R.string.InuClearHints, BUTTON_CLEAR_HINTS),
                SearchRegistry.Entry("stories", R.string.InuStories, SECTION_STORIES),
                SearchRegistry.Entry("hide-ai-features", R.string.InuHideAiFeatures, SECTION_HIDE_AI_FEATURES),
                SearchRegistry.Entry("hide-suggestions", R.string.InuHideSuggestions, SECTION_HIDE_SUGGESTIONS),
            ),
        )
    }
}
