package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.server.TownDispatch;
import io.github.jimbozoomer.jugcraft.town.guests.GuestFavors;
import io.github.jimbozoomer.jugcraft.town.guests.GuestMilestoneMeals;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/** The town as a visitor sees it, from the first directory sign to a home of their own. */
final class TownGuides {
    private TownGuides() {}

    static void add(GuideAtlas atlas) {
        square(atlas);
        market(atlas);
        home(atlas);
        guests(atlas);
        outings(atlas);
        feast(atlas);
    }

    private static String itemId(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }

    private static void square(GuideAtlas atlas) {
        int totalWeight = TownDispatch.PRIZES.stream().mapToInt(TownDispatch.Prize::weight).sum();
        var g = new PictureGuide(atlas, "town_square", "Town life", "Market square", "market_directory");
        g.step("start", "market_directory", "Who can help?",
                "Use /neighbors. Search a name or trade. Choose a resident and check Work to see where to find them.").at(0, 0)
                .flow("market_directory|Neighbors", "minecraft:name_tag|Name or job", "market_watch_book|Work", "minecraft:compass|Pin post");
        g.step("desk", "market_directory", "A directory at home",
                "Place the Market Directory at a desk and open it to browse the same list without a command.", "start").at(-72, 0)
                .grid("Market Directory", ".e.", "fb.", "ppp").stock()
                .key('e', "minecraft:emerald|Emerald").key('f', "minecraft:feather|Feather")
                .key('b', "minecraft:book|Book").key('p', "minecraft:oak_planks|Planks");
        g.step("friends", "minecraft:name_tag", "Meet the neighbors",
                "Open Friends, pick someone from the list and choose Find to see their own work post.", "desk").at(-142, -55)
                .flow("market_directory|Resident", "minecraft:name_tag|Friends", "minecraft:compass|Find");
        g.step("news", "market_delivery", "Read the delivery news",
                "Check News for the last six deliveries from the past three server hours. Reopen the directory to refresh.", "desk").at(-142, 55)
                .flow("town_commission_board|Delivery", "market_directory|News", "market_delivery|Next goods");
        g.step("pin", "minecraft:compass", "Follow the pin",
                "Pin work post gives turns in the Overworld. The marker stays at work when a resident leaves.", "start").at(0, -83)
                .flow("minecraft:compass|Pin", "minecraft:arrow|Turn", "minecraft:oak_sign|At the post", "market_directory|Unpin");
        g.step("hours", "minecraft:clock", "Missed the baker?",
                "The bakery and General Store open at 7 am and close at 6 pm. Look for the glowing signs over the doors.", "pin").at(73, -144)
                .flow("minecraft:clock|7 am", "market_bread_sign|Bakery", "minecraft:bread|Bread")
                .flow("minecraft:clock|6 pm", "minecraft:lantern|Inns", "minecraft:cooked_beef|Supper");
        g.step("inn", "minecraft:lantern", "After closing time",
                "Try an innkeeper for essentials at any hour. Check prices in Jugs before buying.", "hours").at(145, -144)
                .flow("minecraft:lantern|Inn", "minecraft:torch|Torches", "minecraft:white_bed|Beds")
                .flow("minecraft:lantern|Inn", "minecraft:bread|Bread", "minecraft:cooked_beef|Steak");
        g.step("public", "minecraft:ender_chest", "Public or private?",
                "Use doors and public workstations. Town storage is protected. The bank's ender chest holds your own items.", "pin").at(-73, -144)
                .flow("minecraft:oak_door|Enter", "minecraft:crafting_table|Craft", "minecraft:enchanting_table|Enchant")
                .flow("atm|Bank", "minecraft:ender_chest|Own stash");
        g.step("board", "town_commission_board", "Deliver to the city",
                "Pick a market request. Deliver plain items from your bag in batches. Each player collects separately.", "start").at(76, 0)
                .flow("minecraft:wheat|32 wheat", "town_commission_board|Deliver", "market_baker_book|Collect book")
                .flow("minecraft:arrow|32 arrows", "town_commission_board|Deliver", "market_watch_book|Collect book")
                .jump("market_studies", "board");
        g.step("pay", "minecraft:gold_ingot", "Collect Jugs",
                "Leave space for the book and press Collect Jugs. Paid quotas refresh hourly. Unpaid progress carries over.", "board").at(151, 0)
                .flow("stolas_starflower|8 flowers", "market_garden_book|Garden book", "minecraft:gold_nugget|1 Jug")
                .flow("copper_wire|16 wire", "market_power_book|Power book", "minecraft:gold_ingot|2 Jugs");
        g.step("dispatch", "minecraft:paper", "Read the Town Dispatch",
                "Use /bulletin to reopen the town news. Hover over Open parcel to see the odds of each gift.", "start").at(0, 84)
                .flow("minecraft:paper|/bulletin", "minecraft:book|Turn pages", "market_parcel|Open parcel");
        g.step("gift", "market_parcel", "A parcel each day",
                "Leave room for one surprise. Each player gets a new draw each UTC day. Hover for prize details.", "dispatch").at(0, 151)
                .display("Quantity and chance per draw", TownDispatch.PRIZES.stream()
                        .map(p -> itemId(p.item()) + "|" + p.count() + "x  " + (p.weight() * 100 / totalWeight) + "%")
                        .toList());
        g.step("visits", "minecraft:poppy", "Visit a guest",
                "Meet a town guest to see today's request. Gifts and errands build friendship.", "friends").at(-212, -55)
                .flow("minecraft:poppy|Meet", "minecraft:book|Request", "minecraft:bundle|Help")
                .jump("town_guests", "start");
        g.step("sales", "farm_stand", "Open your own stand",
                "Want to sell to passing players? Pick a spot where you can build and stock your own crates.", "board").at(148, 70)
                .flow("minecraft:orange_wool|Awning", "farm_stand|Place", "minecraft:apple|Stock")
                .jump("town_market", "start");
    }

    private static void market(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "town_market", "Town life", "Roadside stands", "farm_stand");
        g.step("start", "farm_stand", "Raise a striped awning",
                "Place the stand on two free blocks side by side where you can build. Whoever places it owns it.").at(0, 0)
                .grid("Farm stand", "owo", "pcp", "php").stock()
                .key('o', "minecraft:orange_wool|Orange wool").key('w', "minecraft:white_wool|White wool")
                .key('p', "minecraft:oak_planks|Planks").key('c', "minecraft:chest|Chest")
                .key('h', "minecraft:hay_block|Hay bale");
        g.step("crates", "market_basket", "Fill six crates",
                "Open the stand and load one stack per crate. Try a fruit stall with a different item in each place.", "start").at(72, 0)
                .scene("Example stock, left to right", "abcdef")
                .key('a', "minecraft:apple|Apple").key('b', "pear|Pear")
                .key('c', "peach|Peach").key('d', "orange|Orange")
                .key('e', "lemon|Lemon").key('f', "plum|Plum")
                .jump("farm_orchard", "start");
        g.step("price", "market_prices", "Chalk a unit price",
                "Select the button under a crate. Raise or lower its price in steps of 1, 10, 100 or 1,000 Jugs per item.", "crates").at(145, 0)
                .flow("pear|Pick pears", "market_prices|Set price", "market_till|Jugs each");
        g.step("buyer", "market_till", "One click buys one",
                "As a visitor, check the price below a crate. Buy takes one item and sends the Jugs straight to the owner.", "price").at(217, 0)
                .flow("market_prices|Read price", "minecraft:bundle|Check space", "pear|Buy one");
        g.step("help", "peepo_companion:companion_planner", "Keep it stocked",
                "Place one sample per crate. Assign either end of the stand with your own helper's planner and link a Supply.", "crates").at(74, 75)
                .flow("minecraft:chest|Pears", "peepo_companion:companion_planner|Assign", "farm_stand|Restock")
                .jump("farm_routes", "start");
        g.step("sample", "pear", "Why is this crate empty?",
                "The crate remembers its last item even after it sells out. Supply an exact match and check the job Filter.", "help").at(145, 75)
                .flow("pear|Sample", "market_basket|Empty crate", "pear|Supply", "market_basket|Refilled")
                .flow("minecraft:apple|New stock", "market_basket|New sample", "minecraft:apple|Supply");
        g.step("shop", "market_chest", "Selling for a company",
                "Control a company to place a Market Chest. Choose a company and set each item's price to list on Commodities.", "start").at(-72, 0)
                .flow("market_chest|Stock", "market_prices|Set price", "exchange_guide|Listed", "market_till|Treasury")
                .jump("exchange", "20");
        g.step("pause", "minecraft:hopper", "Withdraw an offer",
                "Pause new listings, then use Take back with space in the chest. Hoppers can feed it but cannot empty it.", "shop").at(-142, 0)
                .flow("minecraft:hopper|Restock", "market_chest|Chest", "exchange_guide|Listed")
                .flow("minecraft:lever|Pause", "exchange_guide|Take back", "market_chest|Unsold");
    }

    private static void home(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "town_home", "Town life", "City apartments", "counterweight_lift");
        g.step("start", "minecraft:oak_door", "Shop for a room",
                "Use /apartment list to check vacancies and Jugs per week. Visit a court manager or the room to rent it.").at(0, 0)
                .flow("minecraft:book|Listings", "minecraft:oak_sign|Room ID", "market_seat|Manager", "minecraft:oak_door|View");
        g.step("west", "minecraft:oak_boat", "Western waterfront",
                "Check the three waterfront courts. Compare weekly prices and look on the top floor for a penthouse.", "start").at(-76, -58)
                .flow("minecraft:oak_door|200 Jugs", "minecraft:bookshelf|350 Jugs", "minecraft:lantern|600 Jugs");
        g.step("inn", "minecraft:lantern", "South Square Inn",
                "Look upstairs for the smaller room, suite and penthouse. Check the current listing before paying.", "start").at(76, -58)
                .flow("minecraft:oak_door|500 Jugs", "minecraft:bookshelf|750 Jugs", "minecraft:lantern|1,200 Jugs");
        g.step("tour", "minecraft:spyglass", "Take a tour",
                "Talk to the manager. Browse with the arrows and try Reverse angle. Your character stays at the desk.", "west", "inn").at(0, -119)
                .flow("market_seat|Desk", "minecraft:spyglass|View", "minecraft:arrow|Next room", "minecraft:spyglass|Reverse");
        g.step("pay", "market_till", "Confirm a week",
                "Check the price and confirm Rent. A lease covers seven real days. Keep one apartment at a time.", "tour").at(0, -187)
                .flow("minecraft:oak_door|Rent", "market_prices|Check price", "market_till|Confirm", "minecraft:clock|7 days");
        g.step("lift", "counterweight_lift", "Choose a floor",
                "Stand on the lift and use it empty-handed. Hover over a destination for rooms, locks and vacancies.", "start").at(-82, 32)
                .scene("Stand on the controls", ".l.")
                .tier("...")
                .tier(".l.")
                .tier("...")
                .tier(".l.")
                .key('l', "counterweight_lift|Lift stop")
                .flow("counterweight_lift|Stand", "minecraft:arrow|Pick floor", "minecraft:oak_door|Find room");
        g.step("lock", "minecraft:iron_door", "Set the lock",
                "Use /apartment lock ID or /apartment unlock ID. Replace ID with the room name. New leases start unlocked.", "lift").at(-151, 32)
                .flow("minecraft:book|Room ID", "minecraft:iron_door|Lock", "minecraft:oak_door|Unlock");
        g.step("decorate", "minecraft:bookshelf", "Furnish the room",
                "Use single-block furnishings in empty spaces. Leave the doorway open. The building itself stays protected.", "start").at(0, 86)
                .scene("A reading nook", "bbl.", ".rr.", ".rr.", "...c")
                .key('b', "minecraft:bookshelf|Bookshelf").key('l', "minecraft:lantern|Lamp")
                .key('r', "minecraft:red_carpet|Rug").key('c', "minecraft:barrel|Storage");
        g.step("renew", "minecraft:clock", "Renew from anywhere",
                "Use /apartment renew ID when one week or less remains. This buys one more week at the current rate.", "start").at(82, 32)
                .flow("minecraft:book|Room ID", "minecraft:clock|≤7 days", "market_till|Renew", "minecraft:clock|+7 days");
        g.step("move", "minecraft:bundle", "Pack before leaving",
                "Remove all furnishings before /apartment leave ID. Moving out ends paid time. Expired tenants can still pack.", "decorate").at(0, 154)
                .flow("minecraft:barrel|Empty", "minecraft:iron_axe|Remove", "minecraft:bundle|Pack", "minecraft:oak_door|Leave");
        g.step("reclaim", "minecraft:barrel", "After a staff move-out",
                "After staff pack your expired apartment, make room in your bag. Use /apartment reclaim near the old room.", "move").at(75, 154)
                .flow("minecraft:oak_door|Return", "minecraft:bundle|Make space", "minecraft:barrel|Reclaim");
    }

    private static void guests(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "town_guests", "Town life", "Town friendships", "minecraft:poppy");
        g.step("start", "minecraft:poppy", "Say hello",
                "Right-click a town guest. Check Gifts and Today's errand. Open Activities to chat or spend time together.").at(0, 0)
                .flow("minecraft:poppy|Gifts", "minecraft:book|Preferences")
                .flow("minecraft:paper|Errand", "minecraft:bundle|Bring goods")
                .flow("minecraft:bell|Activities", "minecraft:name_tag|Chat");
        g.step("gifts", "minecraft:pink_tulip", "Pick a favorite",
                "Check Gifts for three favorites with a +10 bonus. Hold one in your main hand and choose Give held item.", "start").at(-76, 0)
                .flow("minecraft:book|Gifts", "minecraft:pink_tulip|Pick one", "minecraft:bundle|Main hand", "minecraft:poppy|Give");
        g.step("wild", "minecraft:blue_orchid", "Flowers from a walk",
                "Each flower is a separate gift. Here are the base points before the favorite bonus.", "gifts").at(-145, -56)
                .flow("minecraft:poppy|Poppy +4", "minecraft:cornflower|Cornflower+5", "minecraft:blue_orchid|Orchid +6", "minecraft:sunflower|Sunflower +7");
        g.step("baked", "minecraft:cake", "Bake a present",
                "Choose one treat for the guest. Keep custom names or other changes off the stack.", "gifts").at(-145, 56)
                .flow("minecraft:cookie|Cookie +5", "minecraft:bread|Bread +6", "minecraft:pumpkin_pie|Pie +10", "minecraft:cake|Cake +15");
        g.step("list", "minecraft:candle", "All the gifts",
                "Choose one plain item. Checks mark item types in your inventory. Favorites get a bonus.", "gifts").at(-212, 0)
                .display("Base affection per item", GuestFavors.GIFTS.stream()
                        .map(gift -> itemId(gift.item()) + "|+" + gift.value()).toList()).stock();
        g.step("help", "minecraft:paper", "Run today's errand",
                "Choose Accept. Bring the plain goods today for up to 30 points. Here's one possible wheat order.", "start").at(0, -86)
                .flow("minecraft:paper|Accept", "minecraft:wheat|16 wheat", "minecraft:bundle|Turn in", "minecraft:written_book|First note");
        g.step("bag", "minecraft:bundle", "What might they ask for?",
                "Each guest asks for one stack from this list. Check the active request before gathering.", "help").at(0, -186)
                .display("Possible errands and quantities", GuestFavors.QUESTS.stream()
                        .map(q -> itemId(q.item()) + "|" + q.count() + (q.count() == 1 ? " item" : " items")).toList());
        g.step("special", "minecraft:feather", "Ask for another errand",
                "Look under Activities for Ask for an errand. Bring the requested goods and choose Hand over the errand.", "help").at(73, -141)
                .flow("minecraft:bell|Activities", "minecraft:feather|Request", "minecraft:bundle|Gather", "minecraft:name_tag|Hand over");
        g.step("notes", "minecraft:written_book", "Save the letters",
                "Your first gift and first completed daily errand each earn a thank-you note. Look out for keepsakes as you go.", "help").at(-74, -141)
                .flow("minecraft:poppy|First gift", "minecraft:written_book|Thanks")
                .flow("minecraft:paper|First errand", "minecraft:written_book|Letter");
        g.step("cap", "minecraft:clock", "Why did the points stop?",
                "Three gifts and 75 points per guest per game day. All activities share that limit. Sleeping won't reset it.", "start").at(0, 83)
                .flow("minecraft:poppy|Gifts", "minecraft:paper|Errand", "minecraft:bell|Activities", "minecraft:clock|75 total");
        g.step("together", "minecraft:bell", "Make plans",
                "Try Activities, then More for other choices. Bring food for a shared meal or find a spot for a fishing trip.", "start").at(76, 0)
                .flow("minecraft:bread|Share food", "minecraft:bell|Activities", "minecraft:fishing_rod|Go fishing")
                .jump("town_outings", "start");
        g.step("bond", "minecraft:amethyst_shard", "Friendship milestones",
                "Watch the affection bar as you visit. New milestones arrive at these four totals.", "together").at(151, 0)
                .flow("minecraft:amethyst_shard|250", "minecraft:amethyst_cluster|500", "minecraft:amethyst_block|750", "minecraft:written_book|1,000");
        g.step("proposal", "minecraft:diamond", "An optional proposal",
                "At 1,000 with an eligible guest, both must be free to marry. Bring one diamond. Confirm within 30 seconds.", "bond").at(225, 0)
                .flow("minecraft:diamond|1 diamond", "minecraft:poppy|Propose", "minecraft:clock|30 seconds", "minecraft:lily_of_the_valley|Confirm");
        g.step("ceremony", "minecraft:lily_of_the_valley", "A church celebration",
                "Once married, request and confirm a ceremony in Activities. Walk to the priest together within two minutes.", "proposal").at(225, -75)
                .flow("minecraft:bell|Activities", "minecraft:written_book|Confirm", "minecraft:clock|2 minutes", "minecraft:lily_of_the_valley|Ceremony");
        g.step("part", "minecraft:writable_book", "Parting ways",
                "Divorce needs a second confirmation. Both partners then wait seven real days before either can remarry.", "proposal").at(225, 75)
                .flow("minecraft:paper|Divorce", "minecraft:writable_book|Confirm", "minecraft:clock|7 real days");
    }

    private static void outings(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "town_outings", "Town life", "Guest activities", "minecraft:fishing_rod");
        g.step("start", "minecraft:bell", "Invite a guest",
                "Talk to a free guest and open Activities. Use More to browse. Take one outing at a time.").at(0, 0)
                .flow("minecraft:name_tag|Meet", "minecraft:bell|Activities", "minecraft:arrow|More", "minecraft:fishing_rod|Invite")
                .jump("town_guests", "start");
        g.step("meal", "minecraft:bread", "Share a meal",
                "Hold one plain food in your main hand and choose Share a meal. Once per guest each day, worth up to 8 points.", "start").at(-70, -60)
                .display("Pick one for a meal", GuestMilestoneMeals.FOODS.stream().map(TownGuides::itemId).toList()).stock();
        g.step("mealcap", "minecraft:pumpkin_pie", "A meal after marriage",
                "A spouse at full affection can still share one meal a day. It uses the food and adds no points.", "meal").at(-142, -60)
                .flow("minecraft:pumpkin_pie|1 pie", "minecraft:bell|Share meal", "minecraft:lily_of_the_valley|Full bond");
        g.step("ground", "minecraft:grass_block", "Pick an outing spot",
                "Stand by your guest near your own or unclaimed ground outside town protection. The search reaches 12 blocks.", "start").at(75, 0)
                .flow("minecraft:grass_block|Clear space", "minecraft:name_tag|Free guest", "minecraft:bell|Invite");
        g.step("pond", "minecraft:fishing_rod", "Go fishing together",
                "Keep three sources open to the air in a 3 × 3 area. A dry bank can be level with the water or one higher.", "ground").at(144, -68)
                .scene("A bank beside still water", "ggg", "www", "www")
                .key('g', "minecraft:grass_block|Bank").key('w', "minecraft:water_bucket|Source")
                .flow("minecraft:fishing_rod|Fishing", "minecraft:clock|3 minutes", "minecraft:poppy|Up to 12");
        g.step("fair", "minecraft:sunflower", "Go to the fair",
                "Leave an open spot two or more blocks away with at least three clear sides. Invite the guest to a fair.", "ground").at(166, 0)
                .scene("Clear ground around the spot", "..g..", "ygggg", "..g..")
                .key('g', "minecraft:grass_block|Clear").key('y', "minecraft:compass|You")
                .flow("minecraft:sunflower|Fair", "minecraft:clock|3 minutes", "minecraft:poppy|Up to 12");
        g.step("board", "minecraft:crafting_table", "A board game afternoon",
                "Leave room beside a table or gather on clear ground. This outing tracks time together. The table stays shut.", "ground").at(144, 68)
                .scene("A place to sit together", "ggg", "gtg", "ggg")
                .key('g', "minecraft:grass_block|Clear").key('t', "minecraft:crafting_table|Table")
                .flow("minecraft:crafting_table|Board game", "minecraft:clock|2 min 30 s", "minecraft:poppy|Up to 12");
        g.step("company", "minecraft:clock", "Stay close",
                "Let the guest arrive. Stay within 16 blocks for at least 75% of the outing. Going beyond 32 ends it.", "start").at(0, 94)
                .flow("minecraft:name_tag|Arrive", "minecraft:clock|Stay close", "minecraft:paper|First outing");
        g.step("spot", "minecraft:oak_door", "Save a visit spot",
                "Use /guests visit spot on clear ground you can build on outside town. Remove with /guests visit clear.", "company").at(-76, 147)
                .flow("minecraft:grass_block|Stand here", "minecraft:compass|Save spot", "minecraft:oak_sign|Home");
        g.step("visit", "minecraft:lantern", "Invite them home",
                "Stay in the same dimension within 128 blocks. Keep the route loaded and use Invite them home in Activities.", "spot").at(-147, 147)
                .flow("minecraft:oak_door|Visit", "minecraft:clock|4 minutes", "minecraft:poppy|Up to 15");
        g.step("rival", "minecraft:rabbit_foot", "A friendly rivalry",
                "Look for two available fictional guests within 16 blocks. Start a friendly rivalry and stay nearby to watch.", "start").at(-79, 40)
                .flow("minecraft:name_tag|Challenge", "minecraft:rabbit_foot|Race", "minecraft:clock|Up to 30 s")
                .flow("minecraft:name_tag|Challenge", "minecraft:spyglass|Stare", "minecraft:clock|10 seconds");
        g.step("notice", "minecraft:paper", "Choose what to share",
                "Receiving Town notices and letting them mention you are separate switches in Activities. Both start off.", "start").at(0, -94)
                .flow("minecraft:bell|Town notices", "minecraft:paper|Receive")
                .flow("minecraft:name_tag|Mention me", "minecraft:paper|Share");
        g.step("invites", "minecraft:lily_of_the_valley", "Invite friends to church",
                "Request the ceremony first. Then use /guests ceremony invite NAME for up to eight guests before confirming.", "notice").at(0, -158)
                .flow("minecraft:lily_of_the_valley|Request", "minecraft:name_tag|Invite", "minecraft:bell|Confirm")
                .jump("town_guests", "ceremony");
    }

    private static void feast(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "town_feast", "Town life", "A shared supper", "roast_chicken");
        g.step("start", "roast_chicken", "Serve four at home",
                "Place a whole feast on the table. Eat a serving when hungry, or use a bowl for a portion to take away.").at(0, 0)
                .flow("roast_chicken|Place whole", "minecraft:bowl|Scoop", "bowl_of_roast_chicken|Take away")
                .flow("bowl_of_roast_chicken|Eat", "minecraft:bowl|Bowl back");
        g.step("chicken", "roast_chicken", "Roast chicken",
                "Cook the chicken and bake the potato first. Mix in any order. Clear the carcass for a bone.", "start").at(-75, -61)
                .grid("Roast chicken", "cpo", "ab.", "...").stock()
                .key('c', "minecraft:cooked_chicken|Cooked bird").key('p', "minecraft:baked_potato|Baked potato")
                .key('o', "onion|Onion").key('a', "minecraft:carrot|Carrot")
                .key('b', "minecraft:bread|Bread")
                .flow("roast_chicken|4 servings", "minecraft:bone|Clear bones");
        g.step("ham", "honey_glazed_ham", "Honey-glazed ham",
                "Use cooked pork and a baked potato. Craft in any order. Watch the front disappear as guests eat.", "start").at(-95, 0)
                .grid("Honey-glazed ham", "pph", "bs.", "...").stock()
                .key('p', "minecraft:cooked_porkchop|Cooked pork").key('h', "minecraft:honey_bottle|Honey")
                .key('b', "minecraft:baked_potato|Baked potato").key('s', "minecraft:sweet_berries|Berries")
                .jump("farm_bees", "bottle");
        g.step("pie", "shepherds_pie", "Shepherd's pie",
                "Cook the chops and potatoes first. Mix in any order. Each serving takes a quarter of the pie.", "start").at(-75, 61)
                .grid("Shepherd's pie", "mmo", "ppc", "...").stock()
                .key('m', "cooked_mutton_chops|Cooked chops").key('o', "onion|Onion")
                .key('p', "minecraft:baked_potato|Baked potato").key('c', "minecraft:carrot|Carrot");
        g.step("harvest", "stuffed_pumpkin", "Pass the pumpkin",
                "Mix in any order. Once all four servings are gone, use the shell again for seeds.", "start").at(0, 95)
                .grid("Stuffed pumpkin", "pbo", "msr", "...").stock()
                .key('p', "minecraft:pumpkin|Pumpkin").key('b', "minecraft:bread|Bread")
                .key('o', "onion|Onion").key('m', "minecraft:brown_mushroom|Brown cap")
                .key('s', "minecraft:sweet_berries|Berries").key('r', "minecraft:baked_potato|Baked potato")
                .flow("stuffed_pumpkin|4 servings", "minecraft:pumpkin_seeds|2 seeds");
        g.step("salad", "gleaming_salad", "A glowing centerpiece",
                "Mix these in any order. The salad gives off light while there are portions left.", "start").at(75, 61)
                .grid("Gleaming salad", "ggc", "mms", "...").stock()
                .key('g', "minecraft:glow_berries|Glow berries").key('m', "minecraft:melon_slice|Melon")
                .key('s', "minecraft:sweet_berries|Berries").key('c', "cabbage|Cabbage");
        g.step("punch", "witchs_brew_punch_bowl", "Fill the punch bowl",
                "Sweet or glow berries add two servings each, up to 12. Take one drink at a time with an empty bottle.", "salad").at(148, 61)
                .grid("Witch's Brew Punch Bowl", "...", "g.g", "gbg").stock()
                .key('g', "minecraft:glass|Glass").key('b', "minecraft:glow_berries|Glow berries")
                .flow("minecraft:sweet_berries|Add berry", "witchs_brew_punch_bowl|2 servings", "minecraft:glass_bottle|Dip", "witchs_brew_punch|Punch");
        g.step("plate", "plate", "Set a place",
                "Use food on a plate to show one piece. Use that spot again with an empty hand to take it back.", "start").at(95, 0)
                .grid("Four plates", "...", "tt.", "...").stock()
                .key('t', "minecraft:white_terracotta|White terra.")
                .flow("plate|Set down", "apple_pie_slice|Add slice", "plate|Take again");
        g.step("tray", "serving_tray", "Build a tasting tray",
                "Use each quarter separately for four foods on a tray. A platter has the same layout. Try a slice of each pie.", "plate").at(168, 0)
                .grid("Serving tray", "...", "s.s", "www").stock()
                .key('s', "minecraft:stick|Stick").key('w', "minecraft:oak_slab|Wood slab")
                .flow("apple_pie_slice|Apple", "pumpkin_pie_slice|Pumpkin", "peach_pie_slice|Peach", "plum_pie_slice|Plum");
        g.step("table", "feast_table", "More people coming?",
                "Set feast tables end to end and fill both sides. Aim at the dish you want to serve.", "start").at(75, -61)
                .flow("feast_table|Join tables", "dinner_roll|Add sides", "cranberry_sauce|Add sauce")
                .jump("trip_harvest", "table");
        g.step("plaza", "giant_turkey_feast", "The town's November feast",
                "During Harvest, look between the church and main road on Nov 4–30. Empty both hands and stand upright to eat.", "start").at(0, -95)
                .scene("North plaza landmarks", "...b...", "ff.t.ff", "rrrrrrr")
                .key('b', "minecraft:bell|Church").key('f', "feast_table|Tables")
                .key('t', "giant_turkey_feast|Turkey").key('r', "minecraft:cobblestone|Main road")
                .flow("feast_table|Town food", "dinner_roll|Eat here")
                .jump("trip_harvest", "serve");
        g.step("share", "dinner_roll", "Save a seat",
                "The town's food lasts one celebration. Both tables start with four portions per dish and the turkey serves 24.", "plaza").at(0, -161)
                .flow("feast_table|West table", "mashed_potatoes_and_gravy|Potatoes", "harvest_pea_casserole|Casserole")
                .flow("feast_table|East table", "turkey_slice|Turkey", "minecraft:pumpkin_pie|Pie")
                .jump("trip_harvest", "turkey");
    }
}
