package vynt;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.Base64;

/** Локальный профиль. Пароль хранится только в виде хеша и никуда не отправляется. */
public class Profile {
    public String nick = "";
    public String salt = "";
    public String hash = "";

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("vynt-profile.json");

    public static Profile load() {
        try {
            Profile p = new Gson().fromJson(Files.readString(FILE), Profile.class);
            if (p != null) return p;
        } catch (Exception ignored) {
        }
        return new Profile();
    }

    public boolean exists() {
        return !hash.isEmpty();
    }

    public boolean create(String newNick, String password) {
        byte[] s = new byte[16];
        new SecureRandom().nextBytes(s);
        nick = newNick;
        salt = Base64.getEncoder().encodeToString(s);
        hash = hash(password, salt);
        try {
            Files.writeString(FILE, new Gson().toJson(this));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean check(String password) {
        return hash.equals(hash(password, salt));
    }

    private static String hash(String password, String salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), Base64.getDecoder().decode(salt), 65536, 256);
            byte[] out = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(out);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
