// Создаёт и проверяет хеши паролей с PBKDF2. В сохранённой строке находятся параметры вычисления, случайная соль и результат.

package org.example.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
/*
Хеширование - это одностороння функция (из хеша обратно пароль не получить)
При сравнивании паролей сравниваются их хеши
 */
public final class PasswordHasher {

    // SecureRandom - криптостойкий генератор случайных чисел для создания "Соли"
    /*
    Соль - это случайная строка (16 байт), которая добавляется к паролю перед хешированием.
    Чтобы у пользователей с одинаковым паролем были разные хеши.
     */
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int ITERATIONS = 600_000;
    // длина итогового хеша в битах 265бит = 32 байта
    private static final int KEY_BITS = 256;

    private PasswordHasher() {
    }

    // при РЕГИСТРАЦИИ hash() создает новую случайную соль
    public static String hash(String password) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        return hashWithSalt(password, salt);
    }

    // При ВХОДЕ matches():
    /* 1) разбивает сохранённую строку по знакам $,
    достаёт из неё ту же соль и вычисляет хеш введённого пароля с этой солью.
       2) Если совпал результат, пароль подошёл.
     */
    public static boolean matches(String password, String storedHash) {
        // Проверка возможна, только если переданы и пароль, и сохранённая строка хеша.
        if (password == null || storedHash == null) {
            return false;
        }

        // Аргумент -1 сохраняет даже пустые части в конце.
        /*
        parts[0]	Название алгоритма pbkdf2-sha256
        parts[1]	Число итераций 600000
        parts[2]	Соль в Base64
        parts[3]	Хеш в Base64
         */
        String[] parts = storedHash.split("\\$", -1);
        if (parts.length != 4 || !"pbkdf2-sha256".equals(parts[0])
                || !Integer.toString(ITERATIONS).equals(parts[1])) {
            return false;
        }

        try {
            byte[] salt = Base64.getDecoder().decode(parts[2]);
            if (salt.length != 16) {
                return false;
            }

            String candidate = hashWithSalt(password, salt);
            // Сравниваем байты сохранённого и заново вычисленного хеша.
            return MessageDigest.isEqual(
                    candidate.getBytes(StandardCharsets.UTF_8),
                    storedHash.getBytes(StandardCharsets.UTF_8));
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private static String hashWithSalt(String password, byte[] salt) {
        char[] passwordChars = password.toCharArray();
        // PBEKeySpec - объект коробка, содержит пароль(в виде байтов), соль, кол-во итераций, длину ключа
        // Он передается в криптографический алгоритм
        PBEKeySpec spec = new PBEKeySpec(passwordChars, salt, ITERATIONS, KEY_BITS);
        try {
            /* PBKDF2WithHmacSHA256 - это название алгоритма.
            Он берет пароль + соль и прогоняет их через HMAC-SHA256 600 000 раз.
            Результат - массив байтов (32 байта).
            Восстановить пароль из этих 32 байт математически невозможно.
             */
            byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            /*
            В бд нельзя сохранить массив байтов, там текстовое поле, кодируем байты в Base64(текст).

             */
            Base64.Encoder encoder = Base64.getEncoder();
            // Сохраняем результат, соль и параметры вместе, чтобы затем повторить вычисление для проверки.
            return "pbkdf2-sha256$" + ITERATIONS + "$"
                    + encoder.encodeToString(salt) + "$" + encoder.encodeToString(hash);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Не удалось вычислить хеш пароля", exception);
        } finally {
            // у PBEKeySpec есть копия passwordChars;
            // clearPassword() затирает элементы массива пустыми строками и удаляет у той переменной ссылку на тот массив
            spec.clearPassword();
            // затираем нулями элементы массива passwordChars (он в моем методе)
            Arrays.fill(passwordChars, '\0');
        }
    }
}