package com.techdaily.app.data.repository;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.io.IOException;

import okhttp3.RequestBody;
import okio.Buffer;

public class UserRepositorySerializationTest {

    private static String textOf(RequestBody body) throws IOException {
        Buffer buffer = new Buffer();
        body.writeTo(buffer);
        return buffer.readUtf8();
    }

    @Test
    public void explicitNullClearsTheProgrammingLanguage() throws IOException {
        // A default Gson writer would drop the null field and send {}, which the API rejects.
        assertEquals("{\"preferredLanguageId\":null}",
                textOf(UserRepository.preferredLanguageBody(null)));
    }

    @Test
    public void selectedLanguageIsSentAsAString() throws IOException {
        assertEquals("{\"preferredLanguageId\":\"lang-id\"}",
                textOf(UserRepository.preferredLanguageBody("lang-id")));
    }

    @Test
    public void displayNameBodyContainsOnlyTheName() throws IOException {
        assertEquals("{\"displayName\":\"Alice\"}",
                textOf(UserRepository.displayNameBody("Alice")));
    }
}
