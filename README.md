# Projectivy Wallpaper Plugin : Photo of the Day

Bing™ Photo of the Day as wallpaper for Projectivy Launcher.

# Usage
- Install the plugin to an Android Tv device with Projectivy Launcher installed
- Go to Projectivy settings > Appearance > Wallpaper and choose "Photo of the Day" in the dropdown list

## Daily refresh in this fork

The first request from Projectivy on a new local calendar day refreshes the Bing list.
The plugin keeps all eight entries by default. Projectivy controls when to request
the list and how often to rotate pictures. There is no midnight background job.

If the download fails or returns an invalid or empty list, the plugin reuses the
last valid list for the same source and retries on the next request. Changing the
source URL forces a new lookup. Clearing the plugin cache removes the saved list.

# Note
This plugin is provided as is, and is not affiliated with Bing™ or Microsoft
If you're a developer and want to create your own wallpaper plugin, check [the sample project](https://github.com/spocky/projectivy-plugin-wallpaper-provider) or use this repository as a base.
Found a bug or want to update the video links ? PR are welcome.
