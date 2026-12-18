package org.linguafranca.pwdb.kdbx.database;

import org.junit.jupiter.api.Test;
import org.linguafranca.pwdb.Credentials;
import org.linguafranca.pwdb.format.KdbxCreds;
import org.linguafranca.pwdb.format.KdbxHeader;
import org.linguafranca.pwdb.format.KdbxStreamFormat;
import org.linguafranca.pwdb.kdbx.jackson.KdbxDatabase;
import org.linguafranca.pwdb.kdbx.jackson.KdbxEntry;
import org.linguafranca.pwdb.Entry;
import org.linguafranca.pwdb.security.Encryption;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Open and save KDBX 4 databases whose key derivation function is Argon2id
 */
public class KdbxArgon2idTest {

    /**
     * Created by KeePassXC 2.7.12: KDBX 4.0, AES-256, Argon2id (64 MiB, 2 iterations, parallelism 4), password "probe1234"
     */
    static final String ARGON2ID_RESOURCE = "V4-AES-Argon2id-probe1234.kdbx";
    static final Credentials ARGON2ID_CREDS = new KdbxCreds("probe1234".getBytes());

    private KdbxDatabase loadResource() throws IOException {
        try (InputStream inputStream = getClass().getClassLoader().getResourceAsStream(ARGON2ID_RESOURCE)) {
            return KdbxDatabase.load(ARGON2ID_CREDS, inputStream);
        }
    }

    private static KdbxHeader header(KdbxDatabase database) {
        return (KdbxHeader) database.getStreamFormat().getStreamConfiguration();
    }

    private static List<String> contents(KdbxDatabase database) {
        List<String> result = new ArrayList<>();
        for (Entry entry : database.findEntries("")) {
            result.add(entry.getUuid() + "|" + entry.getTitle() + "|" + entry.getUsername() + "|"
                    + entry.getPassword() + "|" + entry.getUrl() + "|" + entry.getNotes());
        }
        return result;
    }

    @Test
    public void openKeePassXcArgon2id() throws IOException {
        KdbxDatabase database = loadResource();
        assertEquals(Encryption.KeyDerivationFunction.ARGON2ID, header(database).getKeyDerivationFunction());
        assertFalse(contents(database).isEmpty());
    }

    /**
     * Saving a database loaded from an Argon2id file keeps Argon2id and the content
     */
    @Test
    public void saveKeepsArgon2id() throws IOException {
        KdbxDatabase database = loadResource();
        List<String> before = contents(database);

        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        database.save(ARGON2ID_CREDS, outputStream);

        KdbxDatabase reloaded = KdbxDatabase.load(ARGON2ID_CREDS, new ByteArrayInputStream(outputStream.toByteArray()));
        assertEquals(Encryption.KeyDerivationFunction.ARGON2ID, header(reloaded).getKeyDerivationFunction());
        assertEquals(before, contents(reloaded));
    }

    /**
     * A new database saved with Argon2id chosen explicitly
     */
    @Test
    public void saveNewDatabaseWithArgon2id() throws IOException {
        KdbxDatabase database = new KdbxDatabase();
        KdbxEntry entry = database.newEntry();
        entry.setTitle("Argon2id entry");
        entry.setPassword("secret");
        database.getRootGroup().addEntry(entry);

        KdbxHeader kdbxHeader = new KdbxHeader(4);
        kdbxHeader.setKeyDerivationFunction(Encryption.KeyDerivationFunction.ARGON2ID);
        Credentials credentials = new KdbxCreds("123".getBytes());
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        database.save(new KdbxStreamFormat(kdbxHeader), credentials, outputStream);

        KdbxDatabase reloaded = KdbxDatabase.load(credentials, new ByteArrayInputStream(outputStream.toByteArray()));
        assertEquals(Encryption.KeyDerivationFunction.ARGON2ID, header(reloaded).getKeyDerivationFunction());
        assertEquals("secret", reloaded.findEntries("Argon2id entry").get(0).getPassword());
    }
}
