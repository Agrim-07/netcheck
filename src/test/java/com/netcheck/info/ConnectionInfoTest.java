package com.netcheck.info;

import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ConnectionInfoTest {

    @Test
    void joinsCityAndCountry() throws UnknownHostException {
        ConnectionInfo info = ConnectionInfo.of(InetAddress.getByName("203.0.113.42"),
                new GeoInfo("Example ISP", "Dehradun", "IN"), "Mumbai");

        assertEquals(Map.of("ip", "203.0.113.42", "ipVersion", "IPv4", "isp", "Example ISP",
                "location", "Dehradun, IN", "serverName", "Mumbai"), info.toJson());
    }

    @Test
    void leavesOutWhatIsUnknown() throws UnknownHostException {
        ConnectionInfo info = ConnectionInfo.withoutGeo(InetAddress.getByName("2001:db8::1"), "Mumbai");

        assertEquals(Map.of("ip", "2001:db8:0:0:0:0:0:1", "ipVersion", "IPv6", "serverName", "Mumbai"), info.toJson());
    }

    @Test
    void leavesOutAnEmptyLocation() throws UnknownHostException {
        ConnectionInfo info = ConnectionInfo.of(InetAddress.getByName("203.0.113.42"),
                new GeoInfo("Example ISP", null, " "), "Mumbai");

        assertFalse(info.toJson().containsKey("location"));
    }
}
