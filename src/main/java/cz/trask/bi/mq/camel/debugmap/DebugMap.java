package cz.trask.bi.mq.camel.debugmap;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

public class DebugMap extends TreeMap<String, Object> {
    private final ConcurrentHashMap<String, String> debugMap = new ConcurrentHashMap<>();
    private ThreadInfo engagingThread = null;
    private final AtomicBoolean iteratorEngaged = new AtomicBoolean(false);
    private ThreadInfo creatorThread;

    public record ThreadInfo(String threadName, String threadStack) {
        public ThreadInfo() {
            this(Thread.currentThread().getName(), currentStackTrace());
        }

        @Override
        public String toString() {
            StringBuilder builder = new StringBuilder();

            builder.append("Thread name: " + threadName + System.lineSeparator());
            builder.append("Thread stack: " + System.lineSeparator() + threadStack + System.lineSeparator());

            return builder.toString();
        }
    }

    private class DebugMapEntrySet implements InvocationHandler {
        private final Set<Map.Entry<String, Object>> entrySet;

        public DebugMapEntrySet(Set<Map.Entry<String, Object>> entrySet) {
            this.entrySet = entrySet;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            var result = method.invoke(entrySet, args);

            if (method.getName().equals("iterator")) {
                return Proxy.newProxyInstance(DebugMap.class.getClassLoader(), new Class[] { Iterator.class }, new DebugMapIterator((Iterator<Map.Entry<String, Object>>) result));
            }

            return result;
        }
    }

    private class DebugMapIterator implements InvocationHandler {
        private final Iterator<Map.Entry<String, Object>> iterator;

        public DebugMapIterator(Iterator<Map.Entry<String, Object>> iterator) {
            this.iterator = iterator;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            start("iterator_" + method.getName());

            Object result;

            try {
                result = method.invoke(iterator, args);
            } catch (Throwable t) {
                if (isConcurrentModificationException(t)) {
                    synchronized (DebugMap.class) {
                        StringBuilder sb = new StringBuilder();
                        sb.append("Engaging thread: " + System.lineSeparator() + engagingThread);
                        sb.append("Initial properties: ");
                        sb.append(System.lineSeparator());
                        sb.append("Creator thread: " +  System.lineSeparator() + creatorThread);
                        sb.append(System.lineSeparator());
                        sb.append(System.lineSeparator());
                        sb.append("----- BEGIN ACCESSORS -----");
                        sb.append(System.lineSeparator());
                        for (Map.Entry<String, String> entry : debugMap.entrySet()) {
                            sb.append("Method: " + entry.getKey());
                            sb.append(System.lineSeparator());
                            sb.append("Trace: " + System.lineSeparator() + entry.getValue());
                            sb.append(System.lineSeparator());
                            sb.append(System.lineSeparator());
                        }

                        sb.append("Exception Date: " + DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(LocalDateTime.now()));
                        sb.append(System.lineSeparator());
                        sb.append("----- END ACCESSORS -----");
                        sb.append(System.lineSeparator());
                        sb.append(System.lineSeparator());
                        Files.writeString(Path.of("./logs/access_history.txt"), sb.toString(), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
                    }
                }
                throw t;
            }

            switch (method.getName()) {
                case "hasNext":
                    if (result == Boolean.FALSE) {
                        synchronized (debugMap) {
                            if (Thread.currentThread().getName().equals(engagingThread)) {
                                engagingThread = null;
                                iteratorEngaged.set(false);
                                debugMap.clear();
                            }
                        }

                    }
                    break;
                case "next":
                    if (result == null) {
                        synchronized (debugMap) {
                            if (Thread.currentThread().getName().equals(engagingThread)) {
                                engagingThread = null;
                                iteratorEngaged.set(false);
                                debugMap.clear();
                            }
                        }
                    }
                    break;
            }

            end("iterator_" + method.getName());
            return result;
        }
    }

    public DebugMap() {
        super(String.CASE_INSENSITIVE_ORDER);
    }

    public DebugMap(Map<? extends String, ?> map) {
        // must use the insensitive order
        super(String.CASE_INSENSITIVE_ORDER);
        putAll(map);
    }

    @Override
    public int size() {
        start("size");
        var result = super.size();
        end("size");
        return result;
    }

    @Override
    public boolean isEmpty() {
        start("isEmpty");
        var result= super.isEmpty();
        end("isEmpty");
        return result;
    }

    @Override
    public boolean containsKey(Object key) {
        start("containsKey");
        var result = super.containsKey(key);
        end("containsKey");
        return result;
    }

    @Override
    public boolean containsValue(Object value) {
        start("containsValue");
        var result = super.containsValue(value);
        end("containsValue");
        return result;
    }

    @Override
    public Object get(Object key) {
        start("get");
        var result = super.get(key);
        end("get");
        return result;
    }

    @Override
    public Object put(String key, Object value) {
        start("put");
        var result = super.put(key, value);
        end("put");
        return result;
    }

    @Override
    public Object remove(Object key) {
        start("remove");
        var result = super.remove(key);
        end("remove");
        return result;
    }

    @Override
    public void putAll(Map<? extends String, ?> m) {
        start("putAll");
        super.putAll(m);
        end("putAll");
    }

    @Override
    public void clear() {
        start("clear");
        super.clear();
        end("clear");
    }

    @Override
    public Set<String> keySet() {
        start("keySet");
        var result = super.keySet();
        end("keySet");
        return result;
    }

    @Override
    public Collection<Object> values() {
        start("values");
        var result = super.values();
        end("values");
        return result;
    }

    @Override
    public Set<Map.Entry<String, Object>> entrySet() {
        synchronized (debugMap) {
            if (engagingThread == null) {
                engagingThread = new ThreadInfo();
                iteratorEngaged.set(true);
            }
        }
        start("entrySet");

        var result = (Set<Map.Entry<String, Object>>)Proxy.newProxyInstance(DebugMap.class.getClassLoader(), new Class[] { Set.class }, new DebugMapEntrySet((Set<Map.Entry<String, Object>>) super.entrySet()));
        end("entrySet");
        return result;
    }

    public void markCreator() {
        this.creatorThread = new ThreadInfo();
    }

    private static String currentStackTrace() {
        return Arrays.stream(Thread.currentThread().getStackTrace()).map(StackTraceElement::toString).collect(Collectors.joining(System.lineSeparator()));
    }

    private static String identifier(String name) {
        return name + "_" + Thread.currentThread().getName();
    }

    private void start(String name) {
        if (iteratorEngaged.get()) {
            debugMap.put(identifier(name), currentStackTrace()+ System.lineSeparator() + "START_" + DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(LocalDateTime.now()));
        }
    }

    private void end(String name) {
        if (iteratorEngaged.get()) {
            debugMap.compute(identifier(name), (k, value) -> value + System.lineSeparator() + "END_" + DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(LocalDateTime.now()));
        }
    }

    private static boolean isConcurrentModificationException(Throwable t) {
        if (t instanceof ConcurrentModificationException) {
            return true;
        } else if (t == null) {
            return false;
        }

        return isConcurrentModificationException(t.getCause());
    }
}
