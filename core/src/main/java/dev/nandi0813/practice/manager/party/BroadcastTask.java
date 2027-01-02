package dev.nandi0813.practice.manager.party;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.server.sound.SoundEffect;
import dev.nandi0813.practice.manager.server.sound.SoundManager;
import dev.nandi0813.practice.manager.server.sound.SoundType;
import dev.nandi0813.practice.util.Common;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

public class BroadcastTask extends BukkitRunnable {

    private final Party party;

    @Getter
    private boolean running = false;

    @Getter
    private int count;

    public BroadcastTask(Party party) {
        this.party = party;
    }

    public void begin() {
        count = 0;
        running = true;
        party.setBroadcastParty(true);

        this.runTaskTimer(ZonePractice.getInstance(), 0, ConfigManager.getInt("PARTY.PUBLIC-BROADCAST-TIME") * 20L);
    }

    @Override
    public void cancel() {
        if (running) {
            running = false;
            party.setBroadcastParty(false);

            Bukkit.getScheduler().cancelTask(this.getTaskId());
            party.setBroadcastTask(new BroadcastTask(party));
        }
    }

    static String formatMessage(Party party) {
        int memberSize = party.getMembers().size();
        return LanguageManager.getString("PARTY.BROADCAST-MSG")
                .replace("%player%", party.getLeader().getName())
                .replace("%memberSize%", String.valueOf(memberSize))
                .replace("%maxPlayerLimit%", String.valueOf(party.getMaxPlayerLimit()))
                .replace("%slotsLeft%", String.valueOf(Math.max(0, party.getMaxPlayerLimit() - memberSize)));
    }

    @Override
    public void run() {
        int times = ConfigManager.getInt("PARTY.BROADCAST-TIMES");
        if (times >= 0 && count >= times) {
            cancel();
            return;
        }

        String broadcastMSG = formatMessage(party);
        SoundEffect sound = SoundManager.getInstance().getSound(SoundType.PARTY_BROADCAST);

        for (Player online : Bukkit.getOnlinePlayers()) {
            Profile profile = ProfileManager.getInstance().getProfile(online);
            if (profile == null) continue;

            switch (profile.getStatus()) {
                case MATCH:
                case FFA:
                case EVENT:
                    continue;
            }

            Party playerParty = PartyManager.getInstance().getParty(online);

            if (playerParty != null
                    && playerParty.equals(party)
                    && !playerParty.getLeader().equals(online)) continue;

            Common.sendMMMessage(online, broadcastMSG);
            sound.play(online);
        }

        count++;
    }
}
