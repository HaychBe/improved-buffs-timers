package com.improvedbuffstimers;

import com.google.gson.Gson;
import com.google.inject.Provides;
import com.improvedbuffstimers.alert.AlertSettings;
import com.improvedbuffstimers.alert.AlertSound;
import com.improvedbuffstimers.alert.AlertStore;
import com.improvedbuffstimers.alert.ExpiryWatcher;
import com.improvedbuffstimers.effect.ActiveEffect;
import com.improvedbuffstimers.effect.BoostTracker;
import com.improvedbuffstimers.effect.ChatTimers;
import com.improvedbuffstimers.effect.EffectFeed;
import com.improvedbuffstimers.effect.EffectTracker;
import com.improvedbuffstimers.effect.EffectType;
import com.improvedbuffstimers.effect.FreezeTimers;
import com.improvedbuffstimers.effect.IconCache;
import com.improvedbuffstimers.effect.TzhaarTimer;
import com.improvedbuffstimers.effect.VarTimers;
import com.improvedbuffstimers.group.GroupManager;
import com.improvedbuffstimers.overlay.RenderOptions;
import com.improvedbuffstimers.group.BuiltInPlace;
import com.improvedbuffstimers.share.ShareManager;
import com.improvedbuffstimers.ui.ConfigPanel;
import com.improvedbuffstimers.ui.Icons;
import java.awt.Color;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.SoundEffectVolume;
import net.runelite.api.WorldEntity;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ActorDeath;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.GraphicChanged;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.NpcChanged;
import net.runelite.api.events.NpcDespawned;
import net.runelite.api.events.NpcSpawned;
import net.runelite.api.events.StatChanged;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import com.improvedbuffstimers.overlay.BarColorStore;
import com.improvedbuffstimers.overlay.GroupOverlay;
import net.runelite.api.MenuAction;
import net.runelite.client.ui.overlay.OverlayMenuEntry;
import net.runelite.client.events.OverlayMenuClicked;
import net.runelite.client.Notifier;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.ui.components.colorpicker.ColorPickerManager;
import net.runelite.client.config.RuneLiteConfig;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.PluginChanged;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.components.ComponentConstants;

@Slf4j
@PluginDescriptor(
	name = "Improved Buffs & Timers",
	description = "Shows buffs, timers and stat boosts in clean, movable overlays",
	tags = {"timers", "buffs", "boosts", "overlay", "potion", "cooldown", "combat", "bars"},
	internalName = "improved-buffs-timers"
)
public class ImprovedBuffsTimersPlugin extends Plugin
{
	private static final int MIN_TEXT_SIZE = 8;
	/** Alerts still fire, in the last second, when the colour warning is set to 0. */
	private static final long MIN_ALERT_MILLIS = 1000;

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private ImprovedBuffsTimersConfig config;

	@Inject
	private RuneLiteConfig runeLiteConfig;

	@Inject
	private IconCache iconCache;

	@Inject
	private ConfigManager configManager;

	@Inject
	private Gson gson;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private EventBus eventBus;

	@Inject
	private Notifier notifier;

	@Inject
	private ColorPickerManager colorPickerManager;

	@Inject
	private PluginManager pluginManager;

	private final RenderOptions options = new RenderOptions();
	private EffectTracker effects;
	private VarTimers varTimers;
	private BoostTracker boosts;
	private FreezeTimers freezes;
	private ChatTimers chatTimers;
	private TzhaarTimer tzhaar;
	private EffectFeed feed;
	private AlertStore alerts;
	private BarColorStore barColors;
	private ShareManager share;
	private final ExpiryWatcher expiryWatcher = new ExpiryWatcher();
	/** Watches layout mode's stand-ins during a test countdown, so alerts can be tried. */
	private final ExpiryWatcher sampleWatcher = new ExpiryWatcher();
	private GroupManager groups;
	private ConfigPanel panel;
	private NavigationButton navButton;

	@Override
	protected void startUp()
	{
		effects = new EffectTracker();
		varTimers = new VarTimers(client, effects);
		freezes = new FreezeTimers(client, effects);
		chatTimers = new ChatTimers(client, effects);
		tzhaar = new TzhaarTimer(client, effects, config);
		boosts = new BoostTracker(client);
		feed = new EffectFeed(effects, boosts);
		alerts = new AlertStore(configManager, gson);
		alerts.load();
		barColors = new BarColorStore(configManager, gson);
		barColors.load();
		expiryWatcher.reset();
		sampleWatcher.reset();
		groups = new GroupManager(this, overlayManager, configManager, gson, feed, iconCache, options, this::openPanel, client::getRealDimensions);
		groups.setSampleFirst(id -> alerts.get(id).isAny());
		applyConfig();
		groups.start();

		share = new ShareManager(groups, alerts, barColors, configManager, gson, client::getRealDimensions,
			this::applyAlerts, this::applyBarColors);
		panel = new ConfigPanel(groups, share, alerts, this::applyAlerts, this::previewSound, barColors, this::applyBarColors, colorPickerManager, iconCache, this::isCoreTimersEnabled, this::openSettings);
		navButton = NavigationButton.builder()
			.tooltip("Improved Buffs & Timers")
			.icon(Icons.panelIcon())
			.priority(1)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navButton);

		// If the plugin is switched on mid-session, pick up what is already running.
		clientThread.invokeLater(() ->
		{
			if (client.getGameState() == GameState.LOGGED_IN && varTimers != null)
			{
				varTimers.readCurrentState();
				boosts.refresh();
			}
		});
	}

	@Override
	protected void shutDown()
	{
		clientToolbar.removeNavigation(navButton);
		navButton = null;
		panel.shutDown();
		panel = null;
		groups.stop();
		groups = null;
		freezes.reset();
		effects.clear();
		boosts.reset();
		varTimers = null;
		iconCache.clear();
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		varTimers.onVarChanged(event.getVarbitId(), event.getVarpId(), event.getValue());
	}

	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		boosts.onStatChanged(event.getSkill());
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		// Checked before expired timers are dropped, so one that ends exactly now still counts
		fireAlerts();
		effects.pruneExpired();
		freezes.onGameTick();
		boosts.onGameTick();
		updatePlace();
	}

	/** Works out where the player is, for groups that only show at certain places. */
	private void updatePlace()
	{
		int region = -1;
		final Player player = client.getLocalPlayer();
		if (player != null)
		{
			final LocalPoint local = inMainWorld(player.getLocalLocation());
			if (local != null)
			{
				// In an instance this is the square it was copied from, the same for everyone's copy
				region = WorldPoint.fromLocalInstance(client, local).getRegionID();
			}
		}
		setLocation(region, BuiltInPlace.signalled(client.getVarbitValue(VarbitID.RAIDS_CLIENT_INDUNGEON),
			client.getVarbitValue(VarbitID.TOB_CLIENT_PARTYSTATUS), client.getTopLevelWorldView().isInstance()));
	}

	/** A boat's deck is a little map of its own; this gives where on the main map someone aboard is. */
	@Nullable
	private LocalPoint inMainWorld(@Nullable LocalPoint point)
	{
		if (point == null || point.getWorldView() == WorldView.TOPLEVEL)
		{
			return point;
		}
		final WorldEntity boat = client.getTopLevelWorldView().worldEntities().byIndex(point.getWorldView());
		return boat != null ? boat.transformToMainWorld(point) : null;
	}

	private void setLocation(int region, Set<BuiltInPlace> signals)
	{
		if (groups.setLocation(region, signals))
		{
			SwingUtilities.invokeLater(() ->
			{
				if (panel != null)
				{
					panel.locationChanged();
				}
			});
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		tzhaar.onGameStateChanged(event.getGameState());
		if (event.getGameState() == GameState.LOGIN_SCREEN || event.getGameState() == GameState.HOPPING)
		{
			setLocation(-1, Collections.emptySet());
		}
		if (event.getGameState() == GameState.LOADING)
		{
			varTimers.onLoading();
		}

		switch (event.getGameState())
		{
			case LOGIN_SCREEN:
			case HOPPING:
				effects.remove(EffectType.TELEBLOCK);
				boosts.resetTimers();
				// Time keeps passing while logged out, so a timer may have run out unseen.
				// Without this its alert would go off, late, on the first tick back in.
				expiryWatcher.reset();
				sampleWatcher.reset();
				break;
		}
	}

	@Subscribe
	public void onGraphicChanged(GraphicChanged event)
	{
		freezes.onGraphicChanged(event.getActor());
	}

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		if (event.getType() == ChatMessageType.SPAM || event.getType() == ChatMessageType.GAMEMESSAGE)
		{
			freezes.onGameMessage(event.getMessage());
			chatTimers.onGameMessage(event.getMessage());
			tzhaar.onGameMessage(event.getMessage());
		}
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		chatTimers.onItemContainerChanged(event.getContainerId(), event.getItemContainer());
	}

	@Subscribe
	public void onNpcSpawned(NpcSpawned event)
	{
		chatTimers.onNpcSpawnedOrChanged(event.getNpc());
	}

	@Subscribe
	public void onNpcChanged(NpcChanged event)
	{
		chatTimers.onNpcSpawnedOrChanged(event.getNpc());
	}

	@Subscribe
	public void onNpcDespawned(NpcDespawned event)
	{
		chatTimers.onNpcDespawned(event.getNpc());
	}

	@Subscribe
	public void onActorDeath(ActorDeath event)
	{
		if (event.getActor() == client.getLocalPlayer())
		{
			effects.removeOnDeath();
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (ImprovedBuffsTimersConfig.GROUP.equals(event.getGroup()) && ImprovedBuffsTimersConfig.OPEN_PANEL_KEY.equals(event.getKey()))
		{
			// The settings screen has no buttons, so a tick box stands in for one: any click opens the panel
			openPanel();
			return;
		}
		if (ImprovedBuffsTimersConfig.GROUP.equals(event.getGroup())
			&& (event.getKey().startsWith(GroupManager.CORNER_KEY_PREFIX) || event.getKey().startsWith(GroupManager.PIN_KEY_PREFIX)))
		{
			// A group's saved position, written by the overlay itself; nothing to re-apply
			return;
		}

		if (ImprovedBuffsTimersConfig.GROUP.equals(event.getGroup()) || RuneLiteConfig.GROUP_NAME.equals(event.getGroup()))
		{
			applyConfig();
			clientThread.invokeLater(() ->
			{
				if (boosts != null && client.getGameState() == GameState.LOGGED_IN)
				{
					boosts.refresh();
				}
			});
		}
	}

	@Subscribe
	public void onPluginChanged(PluginChanged event)
	{
		// Keeps the "core plugin is also on" note in the panel up to date
		refreshPanel();
	}

	@Subscribe
	public void onProfileChanged(ProfileChanged event)
	{
		// Groups are saved per profile
		groups.stop();
		groups.start();
		alerts.load();
		applyAlerts();
		barColors.load();
		applyBarColors();
		share.reloadSaved();
		refreshPanel();
	}

	/** Opens the plugin's settings, the same way RuneLite does for an overlay's Configure option. */
	private void openSettings()
	{
		final GroupOverlay overlay = groups != null ? groups.anyOverlay() : null;
		if (overlay != null)
		{
			eventBus.post(new OverlayMenuClicked(
				new OverlayMenuEntry(MenuAction.RUNELITE_OVERLAY_CONFIG, OverlayManager.OPTION_CONFIGURE, "Improved Buffs & Timers"),
				overlay));
		}
	}

	/** Runs the alerts for any timer that has just dropped under the warning time. Client thread only. */
	private void fireAlerts()
	{
		final long threshold = Math.max(MIN_ALERT_MILLIS, config.warningSeconds() * 1000L);
		final long now = System.currentTimeMillis();
		runAlerts(expiryWatcher.check(effects.getActive(), now, threshold));
		runAlerts(sampleWatcher.check(groups.testSamples(), now, threshold));
	}

	private void runAlerts(List<ActiveEffect> due)
	{
		for (int i = 0, n = due.size(); i < n; i++)
		{
			final ActiveEffect effect = due.get(i);
			final AlertSettings settings = alerts.get(effect.getId());
			if (!settings.isAny() || groups.isTurnedOff(effect.getId(), effect.getCategory()))
			{
				continue;
			}
			if (settings.isNotify())
			{
				notifier.notify(effect.getName() + " is about to run out");
			}
			if (settings.isSound())
			{
				client.playSoundEffect(settings.soundOrDefault().soundEffectId(), alertVolume());
			}
		}
	}

	/** Plays a sound once, so it can be heard while choosing one. Works only while logged in. */
	private void previewSound(AlertSound sound)
	{
		clientThread.invoke(() ->
		{
			if (client.getGameState() == GameState.LOGGED_IN)
			{
				client.playSoundEffect(sound.soundEffectId(), alertVolume());
			}
		});
	}

	/** The volume setting (a percentage) on the game's own scale, where the loudest is {@link SoundEffectVolume#HIGH}. */
	private int alertVolume()
	{
		return Math.max(1, Math.round(config.alertVolume() * SoundEffectVolume.HIGH / 100f));
	}

	/** Passes the per-effect bar colours to the overlays; call after one changes. */
	private void applyBarColors()
	{
		options.barColors = barColors.colors();
	}

	/** Passes the per-effect flash colours to the overlays; call after alert settings change. */
	private void applyAlerts()
	{
		options.flashColors = alerts.flashColors(config.linkBoostTimers());
		if (groups != null)
		{
			// Stand-ins favour effects with an alert set, so they may need choosing again
			groups.settingsChanged();
		}
	}

	private void openPanel()
	{
		SwingUtilities.invokeLater(() ->
		{
			if (navButton != null)
			{
				clientToolbar.openPanel(navButton);
			}
		});
	}

	private void refreshPanel()
	{
		SwingUtilities.invokeLater(() ->
		{
			if (panel != null)
			{
				panel.rebuild();
			}
		});
	}

	private boolean isCoreTimersEnabled()
	{
		for (Plugin plugin : pluginManager.getPlugins())
		{
			if ("Timers & Buffs".equals(plugin.getName()))
			{
				return pluginManager.isPluginEnabled(plugin);
			}
		}
		return false;
	}

	/** The colour at the given percentage of its own opacity. */
	static Color faded(Color color, int percent)
	{
		final int p = Math.max(0, Math.min(100, percent));
		return p == 100 ? color : new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.round(color.getAlpha() * p / 100f));
	}

	private void applyConfig()
	{
		options.showIcons = config.showIcons();
		options.nameColor = config.nameColor();
		options.warningMillis = config.warningSeconds() * 1000L;
		options.timeColor = config.timeColor();
		options.warningColor = config.warningColor();
		options.flashWarning = config.flashWarning();
		options.lingerMillis = config.lingerSeconds() * 1000L;
		effects.setLingerMillis(options.lingerMillis);
		options.iconSize = config.iconSize();
		options.barWidth = config.barWidth();
		options.barHeight = config.barHeight();
		options.compactSize = config.compactSize();
		// Below 8 points nothing is readable, so treat tiny values as the smallest usable size
		final int textSize = config.textSize();
		options.setFont(config.font().font(), textSize == 0 ? 0 : Math.max(MIN_TEXT_SIZE, textSize));
		final Color background = runeLiteConfig.overlayBackgroundColor();
		options.backgroundColor = faded(background != null ? background : ComponentConstants.STANDARD_BACKGROUND_COLOR, config.textListBackground());
		options.gridTimeInside = config.gridTimeInside();
		boosts.configure(config.boostsShown(), config.showNextBoostChange());
		feed.setLinkBoosts(config.linkBoostTimers());
		applyAlerts();
		applyBarColors();
		groups.settingsChanged();
	}

	@Provides
	ImprovedBuffsTimersConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(ImprovedBuffsTimersConfig.class);
	}
}
