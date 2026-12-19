package games.brennan.dungeonperks.perks.echo;

/** Added to {@code PlayerMobEntity} by {@code mixin/PlayerMobPerksMixin}; read through {@link EchoPerks}. */
public interface EchoPerksHolder {

    EchoPerks dungeontrain$echoPerks();

    void dungeontrain$setEchoPerks(EchoPerks perks);
}
