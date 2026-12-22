package com.buildpc.audit.service;

// Why: accounts live in a higher module, which this one must not depend on.
public interface ActorDirectory {

    String email(long userId);

    String name(long userId);
}
