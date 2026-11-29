package pojlib.account;

import android.app.Activity;

import com.google.gson.Gson;

import org.json.JSONException;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import javax.annotation.Nullable;

import pojlib.util.Constants;
import pojlib.util.GsonUtils;
import pojlib.util.Logger;
import pojlib.util.MSAException;

public class MinecraftAccount {
    public String accessToken;
    public String uuid;
    public String username;
    public boolean isDemoMode = false;
    /** True for accounts that do not authenticate against Mojang/Microsoft (offline mode). */
    public boolean isOffline = false;
    public long expiresOn;
    public String userType = "msa";

    public static MinecraftAccount login(Activity activity, String gameDir, String msToken) throws MSAException, IOException, JSONException {
        Msa instance = new Msa(activity);
        MinecraftAccount account = instance.performLogin(msToken);

        GsonUtils.objectToJsonFile(gameDir + "/" + account.uuid + ".json", account);
        return account;
    }

    /**
     * Creates (or replaces) an offline account. Offline accounts never contact Microsoft,
     * so they can be used without owning the game and without an internet connection.
     * The UUID is derived from the username exactly like vanilla Minecraft does it,
     * which keeps worlds and offline-mode servers consistent.
     */
    public static MinecraftAccount loginOffline(Activity activity, String gameDir, String username) {
        MinecraftAccount account = new MinecraftAccount();
        account.accessToken = "0";
        account.username = username;
        account.uuid = offlineUuid(username);
        account.expiresOn = Long.MAX_VALUE;
        account.isDemoMode = false;
        account.isOffline = true;
        account.userType = "legacy";

        GsonUtils.objectToJsonFile(gameDir + "/" + account.uuid + ".json", account);
        return account;
    }

    /** Same UUID algorithm as vanilla: UUIDv3 of "OfflinePlayer:&lt;name&gt;". */
    public static String offlineUuid(String username) {
        return UUID.nameUUIDFromBytes(("OfflinePlayer:" + username).getBytes(StandardCharsets.UTF_8)).toString();
    }

    public static boolean removeAccount(Activity activity, String uuid) {
        File accountFile = new File(activity.getFilesDir() + "/accounts/" + uuid + ".json");
        File accountCache = new File(Constants.USER_HOME + "/cache_data");

        return accountFile.delete() && accountCache.delete();
    }

    //Try this before using login - the account will have been saved to disk if previously logged in
    public static MinecraftAccount load(String path, String uuid) {
        return GsonUtils.jsonFileToObject(path + "/" + uuid + ".json", MinecraftAccount.class);
    }

    public static String getSkinFaceUrl(MinecraftAccount account) {
        if (account.isDemoMode) {
            return Constants.MINOTAR_URL + "/helm/MHF_Steve";
        } else {
            try {
                // Offline accounts have no Mojang profile, so look the face up by name instead.
                return Constants.MINOTAR_URL + "/helm/" + (account.isOffline ? account.username : account.uuid);
            } catch (NullPointerException e) {
                Logger.getInstance().appendToLog("Username likely not set! Please set your username at Minecraft.net and try again. | " + e);
                return null;
            }
        }
    }
}
