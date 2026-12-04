package com.aegis.hangman;

import java.util.*;

public class Content {
  public static final int VERSION = 1;
  public static final Random R = new Random();

  static class W { final String t; final int tier; W(String t, int tier) { this.t = t; this.tier = tier; } }

  // category -> subcategory ("" if none) -> words, each with a tier (0 easy .. 3 expert)
  static final LinkedHashMap<String, LinkedHashMap<String, ArrayList<W>>> DATA = new LinkedHashMap<>();
  // chance (%) of each word tier for Easy, Medium, Hard, Expert
  static final int[][] MIX = {{50, 50, 0, 0}, {10, 45, 40, 5}, {0, 15, 55, 30}, {0, 0, 30, 70}};
  static final LinkedList<String> recent = new LinkedList<>();

  /** tiers = up to 4 comma-separated lists: tier 0 (easiest) .. tier 3 (hardest). */
  static void add(String cat, String sub, String... tiers) {
    LinkedHashMap<String, ArrayList<W>> m = DATA.get(cat);
    if (m == null) { m = new LinkedHashMap<>(); DATA.put(cat, m); }
    ArrayList<W> l = m.get(sub);
    if (l == null) { l = new ArrayList<>(); m.put(sub, l); }
    for (int t = 0; t < tiers.length && t < 4; t++)
      for (String w : tiers[t].split(",")) { w = w.trim(); if (!w.isEmpty()) l.add(new W(w, t)); }
  }

  static {
    // ---------- PLACES ----------
    add("Cities", "Nigeria",
        "Lagos,Abuja,Kano,Jos,Aba,Ikeja",
        "Ibadan,Enugu,Kaduna,Calabar,Owerri,Ilorin,Warri,Benin City,Abeokuta,Port Harcourt",
        "Maiduguri,Sokoto,Akure,Asaba,Lokoja,Makurdi,Onitsha,Ikorodu,Ogbomosho,Katsina,Osogbo,Ado Ekiti",
        "Nnewi,Zaria,Ijebu Ode,Birnin Kebbi,Jalingo,Damaturu,Abakaliki,Ikot Ekpene");
    add("Cities", "Africa",
        "Accra,Cairo,Nairobi,Dakar,Lome",
        "Kigali,Kampala,Lusaka,Harare,Abidjan,Cotonou,Luanda,Cape Town,Mombasa",
        "Addis Ababa,Johannesburg,Casablanca,Marrakech,Kinshasa,Dar es Salaam,Freetown,Monrovia,Zanzibar",
        "Ouagadougou,Antananarivo,Yamoussoukro,Mogadishu,Nouakchott,Windhoek,Bujumbura,N'Djamena");
    add("Cities", "World",
        "Paris,London,Tokyo,Rome,Dubai,Berlin,Sydney,Miami,Lima",
        "Toronto,Madrid,Bangkok,New York,Moscow,Seoul,Beijing,Vienna,Dublin,Athens,Mumbai,Istanbul",
        "Singapore,Amsterdam,Barcelona,Los Angeles,Copenhagen,Stockholm,Buenos Aires,Rio de Janeiro,Kuala Lumpur,San Francisco,Edinburgh",
        "Reykjavik,Thessaloniki,Ljubljana,Tegucigalpa,Ulaanbaatar,Guadalajara,Vladivostok,Marseille");

    add("Countries", "African Countries",
        "Ghana,Kenya,Egypt,Mali,Togo,Benin,Libya",
        "Nigeria,Senegal,Uganda,Zambia,Sudan,Angola,Morocco,Tunisia,Algeria,Namibia,Rwanda,Ethiopia,Cameroon,Tanzania",
        "Zimbabwe,Botswana,Mozambique,Madagascar,Mauritania,Seychelles,Mauritius,Liberia,Burundi,Eritrea,Gabon,Malawi,Lesotho,Djibouti,Somalia,Gambia,Ivory Coast,South Africa,Sierra Leone",
        "Burkina Faso,Guinea-Bissau,Equatorial Guinea,Eswatini,Cape Verde,Comoros,Sao Tome and Principe");
    add("Countries", "World Countries",
        "Brazil,France,Japan,China,India,Spain,Italy,Canada,Mexico,Peru,Cuba",
        "Germany,Australia,Russia,Argentina,Portugal,Sweden,Norway,Turkey,Greece,Ireland,Jamaica,Colombia,Thailand,Vietnam,Poland,Iceland",
        "Switzerland,Netherlands,Philippines,Indonesia,Singapore,Malaysia,Venezuela,Pakistan,Bangladesh,Afghanistan,Denmark,Finland,Belgium,Austria,Hungary,Ukraine,New Zealand,Saudi Arabia,South Korea",
        "Kazakhstan,Uzbekistan,Azerbaijan,Liechtenstein,Luxembourg,Turkmenistan,Kyrgyzstan,Montenegro,Papua New Guinea");

    add("States", "Nigerian States",
        "Lagos,Kano,Ogun,Oyo,Delta,Rivers,Edo",
        "Kaduna,Enugu,Anambra,Bayelsa,Ekiti,Osun,Plateau,Niger,Kwara,Borno,Sokoto,Abia",
        "Akwa Ibom,Cross River,Adamawa,Gombe,Bauchi,Katsina,Taraba,Benue,Kogi,Imo,Ondo",
        "Ebonyi,Zamfara,Nasarawa,Jigawa,Kebbi,Yobe");
    add("States", "US States",
        "Texas,Ohio,Utah,Iowa,Maine,Idaho,Florida",
        "California,Georgia,Nevada,Oregon,Arizona,Alabama,Hawaii,Alaska,Montana,Kansas,Virginia",
        "Colorado,Louisiana,Minnesota,Wisconsin,Tennessee,Washington,New York,New Jersey,Oklahoma,Maryland,Nebraska",
        "Massachusetts,Mississippi,Pennsylvania,Connecticut,New Hampshire,Rhode Island,South Dakota,North Carolina");

    add("Capitals", "African Capitals",
        "Abuja,Accra,Cairo,Nairobi,Dakar,Lome",
        "Kigali,Kampala,Lusaka,Harare,Luanda,Rabat,Tunis,Algiers,Pretoria",
        "Addis Ababa,Kinshasa,Freetown,Monrovia,Brazzaville,Gaborone,Maputo,Lilongwe,Niamey,Bamako,Conakry,Banjul",
        "Ouagadougou,Antananarivo,Yamoussoukro,Mogadishu,Nouakchott,Windhoek,Bujumbura,N'Djamena");
    add("Capitals", "World Capitals",
        "Paris,London,Tokyo,Rome,Berlin,Madrid,Lima",
        "Moscow,Seoul,Beijing,Vienna,Dublin,Athens,Ottawa,Canberra,Lisbon,Oslo,Havana",
        "Washington DC,Buenos Aires,Copenhagen,Stockholm,Helsinki,Warsaw,Budapest,Bangkok,Brasilia,New Delhi,Jakarta,Kuala Lumpur",
        "Reykjavik,Ulaanbaatar,Tegucigalpa,Ljubljana,Wellington,Islamabad,Montevideo,Bratislava");

    add("Landmarks", "",
        "Sahara,Nile,Niger,Benue,Everest,Amazon",
        "Kilimanjaro,Congo River,Zuma Rock,Olumo Rock,Lake Chad,Victoria Falls,Atlantic,Pacific,Mississippi,Danube,Himalayas,Alps",
        "Mount Cameroon,Obudu Plateau,Yankari Park,Mount Kenya,Kalahari Desert,Great Rift Valley,Serengeti,Niagara Falls,Grand Canyon,Mediterranean,Zambezi River",
        "Chappal Waddi,Gurara Falls,Ogbunike Caves,Okavango Delta,Ngorongoro,Drakensberg,Lake Tanganyika");

    // ---------- FOOD ----------
    add("Foods", "Nigerian",
        "Jollof Rice,Fried Rice,Eba,Semo,Akara,Boli,Beans,Yam,Suya,Plantain",
        "Amala,Fufu,Pounded Yam,Egusi Soup,Moi Moi,Pepper Soup,Efo Riro,Ofada Rice,Ewa Agoyin,Garri,Okra Soup,Ogbono Soup,Banga Soup,Dodo,Kilishi",
        "Edikang Ikong,Afang Soup,Oha Soup,Nkwobi,Asun,Abacha,Tuwo Shinkafa,Miyan Kuka,Bitterleaf Soup,Gbegiri,Ewedu,Isi Ewu,Akpu,Ojojo",
        "Kunun Zaki,Fura da Nono,Danwake,Ikokore,Ofe Nsala,Ayamase,Abula,Kokoro");
    add("Foods", "International",
        "Pizza,Burger,Sushi,Tacos,Pasta,Salad,Steak,Pancakes,Waffles,Noodles",
        "Spaghetti,Shawarma,Lasagna,Hot Dog,Fish and Chips,Curry,Omelette,Sandwich,Fried Chicken,Ice Cream",
        "Paella,Burrito,Dumplings,Croissant,Ramen,Risotto,Falafel,Hummus,Pad Thai,Gnocchi,Quesadilla,Tiramisu,Kebab",
        "Bruschetta,Ratatouille,Moussaka,Gazpacho,Bouillabaisse,Tagliatelle,Fettuccine,Carbonara,Stroganoff,Jambalaya,Guacamole,Schnitzel");
    add("Foods", "Fruits",
        "Mango,Orange,Apple,Banana,Lemon",
        "Pineapple,Pawpaw,Watermelon,Coconut,Guava,Cashew,Tangerine,Avocado,Cherry,Pear,Peach,Lime",
        "Soursop,African Pear,Pomegranate,Grapefruit,Strawberry,Raspberry,Blueberry,Cranberry,Tamarind,Mulberry,Apricot,Passion Fruit",
        "Dragon Fruit,Jackfruit,Starfruit,Persimmon,Kumquat,Breadfruit,Gooseberry,Pomelo,Lychee,Cantaloupe");
    add("Snacks", "",
        "Puff Puff,Chin Chin,Meat Pie,Buns,Chips,Popcorn",
        "Spring Roll,Egg Roll,Doughnut,Sausage Roll,Fish Roll,Cookies,Biscuit,Plantain Chips,Groundnut,Kuli Kuli",
        "Hush Puppy,Samosa,Tigernut,Pretzels,Cupcake,Cashew Nuts,Banana Chips,Coconut Candy,Cheese Sticks",
        "Marshmallows,Peanut Brittle,Caramel Popcorn,Cinnamon Rolls,Shortbread,Macaroons");

    // ---------- PEOPLE ----------
    add("Celebs", "Gospel Ministers",
        "Sinach,Eben,Tope Alabi,Mercy Chinwo",
        "Dunsin Oyekan,Lawrence Oyor,Frank Edwards,Ada Ehi,Victoria Orienze,Kirk Franklin",
        "Nathaniel Bassey,Chioma Jesus,Apostle Joshua Selman,Pastor Adeboye,Sunmisola Agbebi",
        "Apostle Michael Orokpo,Apostle Philip Olubanki,Pastor Chris Oyakhilome");
    add("Celebs", "Worldly Singers",
        "Wizkid,Davido,Rema,Tems,Simi,Teni",
        "Burna Boy,Asake,Olamide,Tiwa Savage,Ruger,2Baba,Flavour",
        "Ayra Starr,Omah Lay,Kizz Daniel,Adekunle Gold,Yemi Alade,Fireboy DML",
        "Johnny Drille,Oxlade,Bella Shmurda,Zinoleesky,Joeboy,Mr Eazi");
    add("Celebs", "World Artists",
        "Drake,Adele,Rihanna,Eminem,Shakira",
        "Beyonce,Bruno Mars,Taylor Swift,Ed Sheeran,Justin Bieber,Bob Marley",
        "Ariana Grande,Billie Eilish,Kendrick Lamar,Lady Gaga,Michael Jackson,Whitney Houston",
        "Stevie Wonder,Lauryn Hill,Frank Ocean,Childish Gambino,Post Malone");
    add("Celebs", "Film Stars",
        "Mercy Johnson,Rita Dominic,Kate Henshaw",
        "Funke Akindele,Genevieve Nnaji,Ramsey Nouah,Pete Edochie,John Boyega,Idris Elba",
        "Toyin Abraham,Nkechi Blessing,Kunle Afolayan,Omotola Jalade,Lupita Nyongo",
        "Richard Mofe-Damijo,Chiwetel Ejiofor");
    add("Celebs", "Comedians",
        "Bovi,Basketmouth,Mark Angel",
        "Mr Macaroni,Broda Shaggi,Woli Arole,Taaooma",
        "I Go Dye,Lasisi Elenu,Real Warri Pikin,Sabinus",
        "Okey Bakassi,Alibaba Akporobome");
    add("Names", "",
        "Josh,Dayo,Bayo,David,Kemi,Ife,Seun,Tolu,Bola,Musa,Peace,Grace,Samuel",
        "Daniel,Joshua,Cynthia,Benson,Emeka,Chidi,Tunde,Fatima,Aisha,Ibrahim,Yusuf,Emmanuel,Blessing,Favour,Precious",
        "Miracle,Mirabel,Gabriela,Daniella,Dominion,Benjamin,Moshood,Ngozi,Folake,Chinedu",
        "Ifeanyi,Adaobi,Oluwaseun,Babatunde,Abdulrahman,Chukwuemeka,Oluwatobiloba");
    add("Schools", "",
        "Treasure",
        "Perfection Gate,Perfection Zone",
        "Folem,Solbeth",
        "");
    add("Schools", "Universities",
        "LASU,Unilag,UNN",
        "Covenant University,Babcock University,Yaba Tech,University of Ibadan,Lagos State University",
        "Obafemi Awolowo University,Ahmadu Bello University,University of Benin,University of Ilorin,Pan Atlantic University",
        "Nnamdi Azikiwe University,Ladoke Akintola University,Bayero University Kano,Rivers State University");
    add("Jobs", "",
        "Doctor,Nurse,Pilot,Driver,Tailor,Baker,Judge,Chef,Farmer,Teacher",
        "Engineer,Lawyer,Barber,Mechanic,Electrician,Plumber,Carpenter,Soldier,Journalist,Banker,Pharmacist,Dentist",
        "Architect,Accountant,Surveyor,Veterinarian,Photographer,Programmer,Entrepreneur,Fashion Designer",
        "Anaesthetist,Radiographer,Ophthalmologist,Paediatrician,Cartographer,Archaeologist,Epidemiologist,Neurosurgeon,Meteorologist");

    // ---------- NATURE ----------
    add("Animals", "Wild Animals",
        "Lion,Zebra,Tiger,Bear,Wolf,Fox,Monkey,Deer",
        "Elephant,Giraffe,Cheetah,Leopard,Gorilla,Rhinoceros,Buffalo,Antelope,Kangaroo,Panda,Hyena,Crocodile,Hippopotamus,Chimpanzee",
        "Porcupine,Armadillo,Pangolin,Orangutan,Wildebeest,Warthog,Mongoose,Meerkat,Platypus,Chameleon,Jaguar,Mandrill,Aardvark",
        "Okapi,Aardwolf,Caracal,Wolverine,Chinchilla,Capybara,Manatee");
    add("Animals", "Birds",
        "Eagle,Owl,Duck,Hen,Parrot,Crow",
        "Peacock,Pigeon,Ostrich,Penguin,Flamingo,Vulture,Sparrow,Pelican,Swan,Falcon,Cockerel",
        "Hummingbird,Woodpecker,Kingfisher,Cormorant,Nightingale,Albatross,Toucan,Hornbill,Weaver Bird,Secretary Bird",
        "Kookaburra,Bird of Paradise,Cassowary,Roadrunner,Spoonbill,Sunbird,Guineafowl,Oystercatcher");
    add("Animals", "Sea Creatures",
        "Shark,Whale,Crab,Fish,Eel,Seal",
        "Dolphin,Octopus,Jellyfish,Lobster,Starfish,Seahorse,Turtle,Shrimp,Stingray,Swordfish,Catfish,Tilapia,Walrus",
        "Barracuda,Hammerhead,Clownfish,Sea Urchin,Manta Ray,Pufferfish,Killer Whale,Humpback,Anchovy,Mackerel,Sardine,Piranha",
        "Narwhal,Nautilus,Cuttlefish,Anglerfish,Coelacanth,Leatherback");
    add("Animals", "Pets and Farm",
        "Dog,Cat,Goat,Cow,Sheep,Horse,Pig,Rabbit",
        "Chicken,Donkey,Turkey,Hamster,Puppy,Kitten,Camel,Tortoise,Goldfish",
        "Guinea Pig,Billy Goat,Bulldog,Alsatian,Labrador,Rottweiler,Chihuahua,Siamese Cat,Mastiff",
        "Dachshund,Pomeranian,Schnauzer,Doberman,Greyhound,Poodle,Husky,Ragdoll");

    // ---------- SPORTS ----------
    add("Sports", "Sports",
        "Football,Tennis,Boxing,Golf,Rugby,Judo",
        "Basketball,Athletics,Swimming,Volleyball,Cricket,Hockey,Cycling,Wrestling,Badminton,Table Tennis,Handball,Karate,Archery",
        "Gymnastics,Weightlifting,Taekwondo,Sprinting,Marathon,High Jump,Long Jump,Javelin,Pole Vault,Triathlon,Snooker,Squash,Fencing,Skateboarding,Decathlon",
        "Heptathlon,Biathlon,Pentathlon,Bobsleigh,Water Polo,Equestrian,Lacrosse,Paragliding,Kickboxing,Windsurfing");
    add("Sports", "Footballers",
        "Messi,Ronaldo,Kanu,Neymar,Salah,Pele",
        "Okocha,Drogba,Haaland,Mbappe,Osimhen,Iwobi,Mikel Obi,Etoo,Beckham,Maradona,Ronaldinho,Zidane,Lookman,Yekini",
        "Victor Moses,Joe Aribo,Ahmed Musa,Wilfred Ndidi,Samuel Chukwueze,Nwankwo Kanu,Jay Jay Okocha,Rashidi Yekini,Taribo West,Sadio Mane",
        "Ademola Lookman,Kelechi Iheanacho,Emmanuel Amunike,Odion Ighalo,Obafemi Martins,Finidi George,Sunday Oliseh,Vincent Enyeama,Zlatan Ibrahimovic,Thierry Henry");
    add("Sports", "Football Clubs",
        "Arsenal,Chelsea",
        "Liverpool,Everton,Barcelona,Real Madrid,Manchester United,Manchester City,Super Eagles",
        "Juventus,Tottenham,Newcastle,Bayern Munich,Enyimba,Kano Pillars,Super Falcons,Remo Stars",
        "Borussia Dortmund,Paris Saint Germain,Atletico Madrid,Rangers International,Shooting Stars,Rivers United");

    // ---------- TECH ----------
    add("Technology", "Hardware",
        "Mouse,Laptop,Phone,Screen,Charger,Router,Printer,Speaker",
        "Keyboard,Monitor,Smartphone,Headphones,Hard Drive,Power Bank,Webcam,Memory Card,Flash Drive,Tablet,Processor,Motherboard",
        "Microphone,Touchscreen,Fingerprint Scanner,Graphics Card,Modem,Bluetooth Speaker,Smartwatch,Drone,Projector,Joystick,Capacitor,Transistor",
        "Semiconductor,Oscilloscope,Microcontroller,Heat Sink,Solid State Drive,Gigahertz,Resistor,Photodiode,Fibre Optic,Voltage Regulator");
    add("Technology", "Software and Internet",
        "Android,Internet,Google,Email,Wifi,Game,Video",
        "Browser,Website,Download,Password,Facebook,WhatsApp,Instagram,Youtube,Telegram,Snapchat,Notification,Wallpaper",
        "Database,Bluetooth,Operating System,Algorithm,Software,Hotspot,Cybersecurity,Spreadsheet,Encryption,Firewall,Hashtag,Streaming,Chatbot,Open Source,Android Studio",
        "Cryptocurrency,Blockchain,Authentication,Virtualization,Compiler,Bandwidth,Phishing,Ransomware,Cloud Computing,Artificial Intelligence,Machine Learning,Neural Network");
    add("Technology", "Coding",
        "Java,Loop,Array,Code,Bug",
        "Variable,Function,Program,Python,Kotlin,Syntax,Server,Script",
        "Recursion,Debugging,Interface,Inheritance,Framework,Repository,Boolean,Integer,Compiler",
        "Polymorphism,Encapsulation,Asynchronous,Concurrency,Serialization,Abstraction,Binary Tree,Garbage Collector,Dependency Injection,Interpreter");

    // ---------- ENTERTAINMENT / CULTURE ----------
    add("Movies", "Nollywood",
        "Jenifa,Lionheart,Chief Daddy",
        "The Wedding Party,King of Boys,Omo Ghetto,October 1,Anikulapo",
        "Living in Bondage,Sugar Rush,Brotherhood,Gangs of Lagos",
        "Battle on Buka Street,Half of a Yellow Sun,The Figurine,Phone Swap");
    add("Movies", "Hollywood",
        "Up,Jaws,Coco,Cars,Shrek,Titanic,Avatar,Frozen,Moana",
        "Aladdin,Barbie,Gladiator,Spider-Man,Black Panther,Avengers,Toy Story,Top Gun,The Matrix,Harry Potter",
        "Inception,Jurassic Park,Finding Nemo,The Lion King,Fast and Furious,Mission Impossible,Oppenheimer,Wakanda Forever",
        "Interstellar,The Shawshank Redemption,Pulp Fiction,Back to the Future,Schindlers List,The Godfather");
    add("Bible", "Books",
        "Genesis,Exodus,John,Mark,Luke,Acts,Ruth,Job",
        "Psalms,Proverbs,Romans,Matthew,Daniel,Isaiah,Esther,Joshua,Judges,Revelation",
        "Leviticus,Numbers,Deuteronomy,Ecclesiastes,Galatians,Ephesians,Philippians,Colossians,Hebrews,Nehemiah,Jeremiah,Ezekiel,Habakkuk",
        "Lamentations,Thessalonians,Zephaniah,Obadiah,Philemon,Haggai,Zechariah,Malachi");
    add("Bible", "People",
        "Adam,Eve,Noah,Moses,David,Jesus,Paul,Peter,John",
        "Abraham,Isaac,Jacob,Joseph,Samuel,Solomon,Daniel,Joshua,Esther,Ruth,Mary,Gideon,Elijah,Goliath,Samson,Delilah,Jonah",
        "Methuselah,Zacchaeus,Lazarus,Barnabas,Bartholomew,Deborah,Rebekah,Hezekiah,Jeremiah,Gabriel,Michael,Timothy,Nicodemus,Shadrach,Meshach,Abednego",
        "Nebuchadnezzar,Melchizedek,Mephibosheth,Bathsheba,Belshazzar,Zerubbabel,Ahithophel,Jehoshaphat");
    add("Brands", "Nigerian",
        "MTN,Glo,Airtel,Dangote,Indomie,Peak Milk,Milo,Maggi",
        "GTBank,Jumia,Konga,Paystack,Flutterwave,Opay,Palmpay,Kuda,Piggyvest,Cowrywise,Chowdeck,Bolt",
        "Access Bank,First Bank,Zenith Bank,Stanbic IBTC,Nigerian Breweries,Cowbell,Hollandia,Golden Penny,Honeywell Flour,Tantalizers,Mr Biggs,Sweet Sensation,Chicken Republic",
        "Interswitch,Cornerstone Insurance,Innoson Motors,Mikano");
    add("Brands", "World",
        "Nike,Adidas,Apple,Google,Samsung,Sony,Coca Cola,Pepsi,Puma",
        "Toyota,Microsoft,Facebook,Amazon,Netflix,Nokia,Tecno,Infinix,Itel,Huawei,McDonalds,Starbucks,Gucci,Rolex",
        "Mercedes Benz,Volkswagen,Lamborghini,Ferrari,Cartier,Under Armour,Louis Vuitton,Tesla,Walmart,Heineken,Nutella,Colgate",
        "Hyundai,Porsche,Maserati,Bugatti,Rolls Royce,Burberry,Balenciaga,Versace,Lululemon");
    add("Pidgin", "",
        "Wahala,Abeg,Oga,Japa,Sabi,Gist,Yawa,Chop,Naija,Oya,Abi,Chai",
        "Pikin,Wetin,Shey,How Far,Na Wa,Sapa,Oyinbo,No Wahala,Wayo,Mumu,Gbam,Ehen",
        "Jara,Kpomo,Gbege,Shakara,Orobo,Egbon,Aproko,Kasala,Wetin Dey,Sharp Sharp,Chop Life,Gbese,Gobe,Kolo",
        "Ogbonge,Odogwu,Wotowoto,Ajebutter,Ajepako");
  }

  public static String[] categories() { return DATA.keySet().toArray(new String[0]); }

  static int rollTier(int diff) {
    int[] m = MIX[Math.max(0, Math.min(3, diff))];
    int r = R.nextInt(100), acc = 0;
    for (int t = 0; t < 4; t++) { acc += m[t]; if (r < acc) return t; }
    return 1;
  }

  /** Multiplayer and anything without a difficulty setting uses Medium. */
  public static String[] pick(String cat) { return pick(cat, 1); }

  /** cat == null -> game picks the main category. Returns {category, subcategory, WORD}. */
  public static String[] pick(String cat, int diff) {
    if (cat == null) { String[] k = categories(); cat = k[R.nextInt(k.length)]; }
    LinkedHashMap<String, ArrayList<W>> m = DATA.get(cat);
    String[] subs = m.keySet().toArray(new String[0]);
    String sub = subs[R.nextInt(subs.length)];
    ArrayList<W> pool = m.get(sub);
    int want = rollTier(diff);
    ArrayList<W> c = new ArrayList<>();
    // look at the wanted tier first, then the nearest tiers, skipping recently used words
    for (int d = 0; d <= 3 && c.isEmpty(); d++) {
      for (int s = -1; s <= 1 && c.isEmpty(); s += 2) {
        int t = want + s * d;
        if (t >= 0 && t <= 3) for (W w : pool) if (w.tier == t && !recent.contains(w.t)) c.add(w);
        if (d == 0) break;
      }
    }
    if (c.isEmpty()) c.addAll(pool);
    W w = c.get(R.nextInt(c.size()));
    recent.add(w.t);
    while (recent.size() > 40) recent.removeFirst();
    return new String[]{cat, sub, w.t.toUpperCase()};
  }
}
