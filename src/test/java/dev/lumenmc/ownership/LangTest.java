package dev.lumenmc.ownership;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class LangTest {
    @Test
    void spanishVariantsGetSpanishAndEverythingElseEnglish() {
        assertEquals("es_ar", Lang.fileFor("es_ar"));
        assertEquals("es_ar", Lang.fileFor("ES_MX"));
        assertEquals("en_us", Lang.fileFor("en_gb"));
        assertEquals("en_us", Lang.fileFor(null));
    }

    @Test
    void bothLangFilesHaveTheSameKeysAndPlaceholders() {
        var en = Lang.load("en_us");
        var es = Lang.load("es_ar");
        assertFalse(en.isEmpty());
        assertEquals(en.keySet(), es.keySet());
        for (String k : en.keySet()) {
            assertEquals(en.get(k).contains("%1$s"), es.get(k).contains("%1$s"), "placeholder in " + k);
        }
    }

    @Test
    void loreIsFormattedInTheClientLanguage() {
        assertEquals("Owner: Lei", Lang.tr("en_us", "lumenownership.lore", "Lei"));
        assertEquals("Dueño: Lei", Lang.tr("es_ar", "lumenownership.lore", "Lei"));
        assertEquals("missing.key", Lang.tr("en_us", "missing.key"));
    }
}
