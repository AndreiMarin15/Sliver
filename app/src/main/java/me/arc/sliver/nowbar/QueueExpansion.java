package me.arc.sliver.nowbar;

public final class QueueExpansion {
    private String current;
    private String expanded;

    public QueueExpansion() {
    }

    public void bind(String str) {
        if (str == null || !str.equals(this.current)) {
            this.expanded = null;
        }
        this.current = str;
    }

    public boolean isExpanded() {
        String str = this.expanded;
        return str != null && str.equals(this.current);
    }

    public boolean toggle(String str) {
        if (str == null || !str.equals(this.current)) {
            return false;
        }
        if (isExpanded()) {
            str = null;
        }
        this.expanded = str;
        return true;
    }

    public void close() {
        this.expanded = null;
    }
}
