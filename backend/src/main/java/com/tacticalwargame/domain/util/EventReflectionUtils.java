package com.tacticalwargame.domain.util;

import com.tacticalwargame.domain.annotation.EventHandler;
import com.tacticalwargame.domain.event.DomainEvent;
import org.reflections.Reflections;
import org.reflections.scanners.Scanners;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class EventReflectionUtils {

    private static final Map<String, Class<? extends DomainEvent>> EVENT_TYPE_MAP = new HashMap<>();

    static {
        Reflections reflections = new Reflections("com.tacticalwargame.domain.event", Scanners.SubTypes);
        Set<Class<? extends DomainEvent>> eventClasses = reflections.getSubTypesOf(DomainEvent.class);
        for (Class<? extends DomainEvent> eventClass : eventClasses) {
            EVENT_TYPE_MAP.put(eventClass.getSimpleName(), eventClass);
        }
    }

    public static Class<? extends DomainEvent> getEventClass(String eventType) {
        return EVENT_TYPE_MAP.get(eventType);
    }

    public static Method findEventHandler(Class<?> aggregateClass, Class<? extends DomainEvent> eventClass) {
        for (Method method : aggregateClass.getDeclaredMethods()) {
            if (method.isAnnotationPresent(EventHandler.class)
                    && method.getParameterCount() == 1
                    && method.getParameterTypes()[0].equals(eventClass)) {
                return method;
            }
        }
        return null;
    }

    public static Map<Class<? extends DomainEvent>, Method> findAllEventHandlers(Class<?> aggregateClass) {
        Map<Class<? extends DomainEvent>, Method> handlers = new HashMap<>();
        for (Method method : aggregateClass.getDeclaredMethods()) {
            if (method.isAnnotationPresent(EventHandler.class)
                    && method.getParameterCount() == 1
                    && DomainEvent.class.isAssignableFrom(method.getParameterTypes()[0])) {
                @SuppressWarnings("unchecked")
                Class<? extends DomainEvent> eventType = (Class<? extends DomainEvent>) method.getParameterTypes()[0];
                handlers.put(eventType, method);
            }
        }
        return handlers;
    }
}
