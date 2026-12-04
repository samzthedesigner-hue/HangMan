package com.aegis.hangman;

import android.view.Gravity;
import android.widget.*;

public class Guide {
  final MainActivity a; final LinearLayout c;

  Guide(MainActivity a) {
    this.a = a;
    c = a.page("How to Play");
    build();
  }

  void head(String s) {
    TextView t = Ui.text(a, s, 18, Ui.ACCENT, true);
    t.setPadding(0, a.dp(18), 0, a.dp(4)); c.addView(t);
  }

  void para(String s) {
    TextView t = Ui.text(a, s, 15, Ui.TEXT, false);
    t.setLineSpacing(0, 1.15f); t.setPadding(0, a.dp(2), 0, a.dp(2)); c.addView(t);
  }

  void bullet(String s) { para("•  " + s); }

  void keyDemo(char ch, int bg, int fg, String text) {
    LinearLayout r = new LinearLayout(a);
    r.setGravity(Gravity.CENTER_VERTICAL); r.setPadding(0, a.dp(6), 0, a.dp(6));
    TextView k = Ui.text(a, "" + ch, 20, fg, true);
    k.setGravity(Gravity.CENTER); k.setBackground(Ui.box(bg, 10, a));
    r.addView(k, new LinearLayout.LayoutParams(a.dp(48), a.dp(48)));
    TextView t = Ui.text(a, text, 15, Ui.TEXT, false);
    t.setPadding(a.dp(14), 0, 0, 0);
    r.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
    c.addView(r);
  }

  void build() {
    head("The goal");
    para("Find the hidden word before the figure is fully hanged. The category (for example Cities) is shown at the top. Words with spaces show a gap between tiles.");

    head("What the key colours mean");
    keyDemo('Q', Ui.KEY, Ui.TEXT, "Not pressed yet.");
    keyDemo('A', Ui.GOOD, Ui.BG, "GREEN: the letter IS in the word. It appears in the tiles.");
    keyDemo('Z', Ui.BAD, Ui.BG, "RED: the letter is NOT in the word. You lose a heart and the gallows draws another body part.");
    para("A pressed key keeps its colour and can't be pressed again.");

    head("The screen");
    bullet("Hearts: your lives. ♥ is a life left, ♡ is a life lost.");
    bullet("Gallows: adds a body part for every wrong letter.");
    bullet("Tiles: the word. Letters appear as you find them.");
    bullet("Top bar: the category and your coins.");

    head("Winning and losing");
    bullet("Win: you earn points, coins and XP, then the next word starts by itself.");
    bullet("Lose: the word is revealed. Choose Revive (" + Game.REVIVE_COST + " coins, gives 3 lives back), New Game or Menu.");

    head("Hints");
    bullet("A hint reveals one random letter and never costs a life.");
    bullet("You get a few free hints per game, depending on difficulty.");
    bullet("After that each hint costs " + Game.HINT_COST + " coins.");
    bullet("Each hint lowers that word's score by 5 points.");

    head("Difficulty");
    para("Change it in Settings. It applies from your next New Game.");
    for (int i = 0; i < 4; i++) para(Game.describe(i));

    head("Scoring and rewards");
    bullet("Points: 10 per letter, plus 5 per life left, minus 5 per hint, multiplied by your difficulty.");
    bullet("Coins: earned on every win. A flawless word (no wrong letters, no hints) gives a bonus.");
    bullet("XP and levels: XP is half your points. More XP means a higher level.");

    head("Continue and New Game");
    bullet("The game saves after every move, so Continue puts you back exactly where you stopped.");
    bullet("New Game asks before it discards an unfinished game.");

    head("Daily streak");
    bullet("Open the game each day to keep your streak. Missing a day resets it to zero.");
    bullet("Every new day gives coins, and the reward grows with your streak.");
    bullet("Bonus coins at 7, 14, 30, 60 and 100 days.");

    head("Missions and achievements");
    bullet("Daily missions: solve 5 words, win one word with no mistakes or hints, solve 3 in a row. Each pays coins.");
    bullet("Achievements unlock automatically and pay 25 coins each. See them under Missions & Achievements.");

    head("Stats and history");
    para("Your totals and your last 100 games are saved on this phone only. Cloud backup needs an account, which comes later.");

    head("Multiplayer (2 to 4 players)");
    bullet("Everyone gets the same word. The host picks only the category, and the game picks the word.");
    bullet("Each player has 6 lives. Hints are off.");
    bullet("A correct letter keeps your turn. A wrong letter passes it.");
    bullet("Win by solving the word, or by being the last player standing.");
    bullet("Green and red keys work the same for everyone.");

    head("Ways to play together");
    para("Pass and play: one phone, passed around.");
    para("Wi-Fi or hotspot: everyone joins the same Wi-Fi or one player's hotspot. The host taps Host, friends tap Join and pick the game. If it doesn't show up, type the IP address shown on the host's screen.");
    para("Bluetooth: everyone turns Bluetooth on and allows the permissions. The host taps Host, then Make my phone visible. Friends tap Join and pick the host's phone, or tap Scan. On Android 11 and below, Location must be on to scan.");
    para("On a network game you have 30 seconds per turn. If it runs out, your turn is skipped with no penalty. Your keyboard is greyed out when it isn't your turn. If someone disconnects they are out and the match continues.");

    head("Settings");
    para("Sound, vibration, difficulty, your player name, and Reset progress (which erases everything).");

    head("Good to know");
    para("Everything works offline. Your coins are stored on this phone only for now.");
  }
}
