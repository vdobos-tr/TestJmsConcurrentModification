package cz.trask.bi.mq.camel.debugmap;

import org.apache.camel.spi.HeadersMapFactory;

import java.util.Map;

public class DebugHeadersMapFactory implements HeadersMapFactory {
    @Override
    public Map<String, Object> newMap() {
        var outMap = new DebugMap();
        outMap.markCreator();
        return outMap;
    }

    @Override
    public Map<String, Object> newMap(Map<String, Object> map) {
        var outMap = new DebugMap(map);
        outMap.markCreator();
        return outMap;
    }

    @Override
    public boolean isInstanceOf(Map<String, Object> map) {
        return map instanceof DebugMap;
    }

    @Override
    public boolean isCaseInsensitive() {
        return true;
    }
}
