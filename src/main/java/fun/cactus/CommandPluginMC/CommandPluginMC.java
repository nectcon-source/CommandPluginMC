package fun.cactus.CommandPluginMC;

import fun.cactus.CommandPluginMC.commands.*;
import net.minecraft.server.pluginSystem.JavaPlugin;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class CommandPluginMC extends JavaPlugin {

    private static final Logger LOGGER = LogManager.getLogger();
    @Override
    public void onLoad() {

        LOGGER.info("Loading...");
    }
    @Override
    public void onEnable() {
        LOGGER.info("Run plugin");

        registerCommand("advancement", AdvancementCommands::register);
        registerCommand("attribute", AttributeCommand::register);
        registerCommand("ban-ip",BanIpCommands::register);
        registerCommand("banlist",BanListCommands::register);
        registerCommand("ban",BanPlayerCommands::register);
        registerCommand("bossbar",BossBarCommands::register);
        registerCommand("clear",ClearInventoryCommands::register);
        registerCommand("clone",CloneCommands::register);
        registerCommand("datapack",DataPackCommand::register);
        registerCommand("debug",DebugCommand::register);
        registerCommand("defaultgamemode",DefaultGameModeCommands::register);
        registerCommand("deop",DeOpCommands::register);
        registerCommand("difficulty",DifficultyCommand::register);
        registerCommand("effect",EffectCommands::register);
        registerCommand("me",EmoteCommands::register);
        registerCommand("enchant",EnchantCommand::register);
        registerCommand("execute",ExecuteCommand::register);
        registerCommand("experience",ExperienceCommand::register);
        registerCommand("fill",FillCommand::register);
        registerCommand("forceload",ForceLoadCommand::register);
        registerCommand("function",FunctionCommand::register);
        registerCommand("gamemode",GameModeCommand::register);
        registerCommand("gamerule",GameRuleCommand::register);
        registerCommand("give",GiveCommand::register);
        registerCommand("help",HelpCommand::register);
        registerCommand("kick",KickCommand::register);
        registerCommand("kill",KillCommand::register);
        registerCommand("list",ListPlayersCommand::register);
        registerCommand("locatebiome",LocateBiomeCommand::register);
        registerCommand("locate",LocateCommand::register);
        registerCommand("loot",LootCommand::register);
        registerCommand("msg",MsgCommand::register);
        registerCommand("op",OpCommand::register);
        registerCommand("pardon",PardonCommand::register);
        registerCommand("particle",ParticleCommand::register);
        registerCommand("playsound",PlaySoundCommand::register);
        registerCommand("publish",PublishCommand::register);
        registerCommand("recipe",RecipeCommand::register);
        registerCommand("reload",ReloadCommand::register);
        registerCommand("replaceitem",ReplaceItemCommand::register);
        registerCommand("save-all",SaveAllCommand::register);
        registerCommand("save-off",SaveOffCommand::register);
        registerCommand("save-on",SaveOnCommand::register);
        registerCommand("say",SayCommand::register);
        registerCommand("schedule",ScheduleCommand::register);
        registerCommand("scoreboard",ScoreboardCommand::register);
        registerCommand("seed",SeedCommand::register); //selection != Commands.CommandSelection.INTEGRATED
        registerCommand("setblock",SetBlockCommand::register);
        registerCommand("setidletimeout",SetPlayerIdleTimeoutCommand::register);
        registerCommand("spawnpoint",SetSpawnCommand::register);
        registerCommand("setworldspawn",SetWorldSpawnCommand::register);
        registerCommand("spectate",SpectateCommand::register);
        registerCommand("spreadplayers",SpreadPlayersCommand::register);
        registerCommand("stop",StopCommand::register);
        registerCommand("stopsound",StopSoundCommand::register);
        registerCommand("summon",SummonCommand::register);
        registerCommand("tag",TagCommand::register);
        registerCommand("team",TeamCommand::register);
        registerCommand("teammsg",TeamMsgCommand::register);
        registerCommand("teleport",TeleportCommand::register);
        registerCommand("tellraw",TellRawCommand::register);
        registerCommand("time",TimeCommand::register);
        registerCommand("title",TitleCommand::register);
        registerCommand("trigger",TriggerCommand::register);
        registerCommand("weather",WeatherCommand::register);
        registerCommand("whitelist",WhitelistCommand::register);
        registerCommand("worldborder",WorldBorderCommand::register);
    }



    @Override
    public void onDisable() {
        LOGGER.info("Disable plugin");
    }
}