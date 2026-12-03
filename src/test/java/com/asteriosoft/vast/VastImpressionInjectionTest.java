package com.asteriosoft.vast;

import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.assertEquals;

/**
 * Injected and existing impressions must be present exactly once, for every VAST version.
 */
public class VastImpressionInjectionTest {

    private static final String[] VERSIONS = {"2.0", "3.0", "4.0", "4.1", "4.2"};

    private static final String EXISTING = "http://existing.example/impression";
    private static final String INJECTED_1 = "http://injected.example/impression1";
    private static final String INJECTED_2 = "http://injected.example/impression2";

    private static final String INLINE = "<VAST version=\"%s\"><Ad id=\"1\"><InLine>" +
            "<AdSystem>test</AdSystem><AdTitle>test</AdTitle>" +
            "<Impression><![CDATA[" + EXISTING + "]]></Impression>" +
            "<Creatives><Creative id=\"1\"><Linear><Duration>00:00:15</Duration>" +
            "<MediaFiles><MediaFile delivery=\"progressive\" type=\"video/mp4\" width=\"640\" height=\"360\">" +
            "<![CDATA[http://media.example/video.mp4]]></MediaFile></MediaFiles>" +
            "</Linear></Creative></Creatives></InLine></Ad></VAST>";

    private static final String WRAPPER = "<VAST version=\"%s\"><Ad id=\"1\"><Wrapper>" +
            "<AdSystem>test</AdSystem>" +
            "<VASTAdTagURI><![CDATA[http://tag.example/vast.xml]]></VASTAdTagURI>" +
            "<Impression id=\"verification\"><![CDATA[" + EXISTING + "]]></Impression>" +
            "</Wrapper></Ad></VAST>";

    @Test
    public void inLineImpressionsAreNotDuplicated() throws Exception {
        for (String version : VERSIONS) {
            assertImpressionsOnce(String.format(INLINE, version), version);
        }
    }

    @Test
    public void wrapperImpressionsAreNotDuplicated() throws Exception {
        for (String version : VERSIONS) {
            assertImpressionsOnce(String.format(WRAPPER, version), version);
        }
    }

    @Test
    public void wrapperImpressionKeepsItsId() throws Exception {
        // VAST 2.0/3.0 wrapper impressions are plain strings and VAST 4.0 rebuilds them, so only 4.1/4.2 keep attributes
        for (String version : new String[]{"4.1", "4.2"}) {
            String result = VastUtils.addVastTrackingUrls(String.format(WRAPPER, version),
                    new VastTrackers(Arrays.asList(INJECTED_1, INJECTED_2), null));
            Assert.assertTrue("VAST " + version + ": " + result, result.contains("id=\"verification\""));
        }
    }

    private static void assertImpressionsOnce(String vast, String version) throws Exception {
        VastTrackers trackers = new VastTrackers(Arrays.asList(INJECTED_1, INJECTED_2), null);

        String result = VastUtils.addVastTrackingUrls(vast, trackers);

        Assert.assertNotNull("VAST " + version, result);
        assertEquals("VAST " + version + ": " + result, 3, count(result, "<Impression"));
        assertEquals("VAST " + version + ": " + result, 1, count(result, EXISTING));
        assertEquals("VAST " + version + ": " + result, 1, count(result, INJECTED_1));
        assertEquals("VAST " + version + ": " + result, 1, count(result, INJECTED_2));
    }

    private static int count(String value, String needle) {
        int count = 0;
        for (int i = value.indexOf(needle); i >= 0; i = value.indexOf(needle, i + needle.length())) {
            count++;
        }
        return count;
    }
}
