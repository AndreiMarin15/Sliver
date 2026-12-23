package me.arc.sliver;

final class QueueExpansion {
    private String current;
    private String expanded;

    QueueExpansion() {
    }

    void bind(String str) {
        if (str == null || !str.equals(this.current)) {
            this.expanded = null;
        }
        this.current = str;
    }

    boolean isExpanded() {
        String str = this.expanded;
        return str != null && str.equals(this.current);
    }

    boolean toggle(String str) {
        if (str == null || !str.equals(this.current)) {
            return false;
        }
        if (isExpanded()) {
            str = null;
        }
        this.expanded = str;
        return true;
    }

    void close() {
        this.expanded = null;
    }
}
