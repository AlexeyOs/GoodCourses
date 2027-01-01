package net.os.goodcourses.entity;

public enum ModerationStatus {
    PENDING("На модерации", "pending"),
    PUBLISHED("Опубликован", "published"),
    CHANGES_REQUESTED("На доработке", "changes-requested"),
    UNPUBLISHED("Снят с публикации", "unpublished"),
    LEGACY_HIDDEN("Архивная карточка", null);

    private final String label;
    private final String view;

    ModerationStatus(String label, String view) {
        this.label = label;
        this.view = view;
    }

    public String getLabel() { return label; }
    public String getView() { return view; }

    public boolean allowsResubmission() {
        return this == CHANGES_REQUESTED || this == UNPUBLISHED;
    }
}
