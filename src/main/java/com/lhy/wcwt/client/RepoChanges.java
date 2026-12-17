package com.lhy.wcwt.client;

/** Added to AE2's client repository, so that what is derived from its content is only built after a change. */
public interface RepoChanges {
    /** A number that is different after every change of the content. */
    long wcwt$contentVersion();
}
