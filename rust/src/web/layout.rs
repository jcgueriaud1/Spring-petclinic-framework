//! The main layout around every view: the navigation bar and the view area (the Flow application's `MainLayout`).

/// A button of the navigation bar.
pub struct NavItem {
    pub caption: &'static str,
    /// A `vaadin:` icon name.
    pub icon: &'static str,
    /// The view's path, without the leading `/`.
    pub path: &'static str,
    /// The button shows the section of the current view.
    pub active: bool,
}

impl NavItem {
    /// The button's id: `nav-` and the view's path, `nav-home` for the welcome view.
    pub fn id(&self) -> String {
        format!("nav-{}", if self.path.is_empty() { "home" } else { self.path })
    }

    pub fn href(&self) -> String {
        format!("/{}", self.path)
    }
}

/// What the layout needs to render around a view.
pub struct Layout {
    pub nav: Vec<NavItem>,
}

impl Layout {
    /// The layout of the view at `path` (without the leading `/`), with that view's section active.
    pub fn for_path(path: &str) -> Self {
        let section = section(path.split('/').next().unwrap_or(""));
        let item = |caption, icon, path: &'static str| NavItem { caption, icon, path, active: path == section };
        Self {
            nav: vec![
                item("Home", "home", ""),
                item("Find owners", "search", "owners"),
                item("Veterinarians", "list", "vets"),
                item("Error", "warning", "oups"),
            ],
        }
    }

    pub fn title(&self) -> &'static str {
        super::PAGE_TITLE
    }
}

/// The navigation bar section a view belongs to: the owner screens are all under "Find owners".
fn section(view: &str) -> &str {
    match view {
        "" | "vets" | "oups" => view,
        _ => "owners",
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn active(path: &str) -> Vec<&'static str> {
        Layout::for_path(path).nav.iter().filter(|i| i.active).map(|i| i.caption).collect()
    }

    #[test]
    fn marks_the_section_of_the_view() {
        assert_eq!(active(""), ["Home"]);
        assert_eq!(active("vets"), ["Veterinarians"]);
        assert_eq!(active("oups"), ["Error"]);
        assert_eq!(active("owners"), ["Find owners"]);
        assert_eq!(active("owner/1"), ["Find owners"]);
        assert_eq!(active("pet-edit/1/new"), ["Find owners"]);
    }

    #[test]
    fn ids_follow_the_view_paths() {
        let ids: Vec<String> = Layout::for_path("").nav.iter().map(NavItem::id).collect();
        assert_eq!(ids, ["nav-home", "nav-owners", "nav-vets", "nav-oups"]);
    }
}
