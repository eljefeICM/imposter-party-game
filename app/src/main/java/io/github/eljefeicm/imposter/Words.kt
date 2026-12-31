package io.github.eljefeicm.imposter

import kotlin.random.Random

/** A secret word, and the vaguer hint an imposter sees instead of it. */
data class Secret(val word: String, val hint: String)

/** Picks a word that has not been used yet, or any word once they have all been used. */
fun pickSecret(used: Set<String>, random: Random = Random.Default): Secret =
    SECRETS.filter { it.word !in used }.ifEmpty { SECRETS }.random(random)

val SECRETS: List<Secret> = """
Pizza|Delivery
Sushi|Raw
Pancakes|Stack
Popcorn|Snack
Chocolate|Melts
Ice cream|Scoop
Hamburger|Layers
Spaghetti|Twirl
Taco|Folded
Birthday cake|Wish
Coffee|Morning
Cheese|Holes
Banana|Peel
Watermelon|Summer
Pineapple|Spiky
Coconut|Tropical
Avocado|Green
Garlic|Smelly
Onion|Tears
Honey|Sticky
Pretzel|Twisted
Doughnut|Ring
Hot dog|Stadium
Soup|Spoon
Salad|Healthy
Bacon|Sizzle
Peanut butter|Spread
Marshmallow|Campfire
Lollipop|Stick
Lemonade|Sour
Bubble gum|Chewy
Ketchup|Bottle
Chilli pepper|Heat
Toast|Crumbs
Gingerbread man|Festive
Elephant|Memory
Penguin|Waddle
Giraffe|Tall
Kangaroo|Pouch
Octopus|Arms
Shark|Fin
Dolphin|Clever
Owl|Night
Parrot|Repeat
Peacock|Show-off
Snake|Slither
Spider|Web
Butterfly|Change
Bee|Busy
Hedgehog|Prickly
Sloth|Slow
Camel|Desert
Panda|Black and white
Zebra|Stripes
Lion|Pride
Monkey|Cheeky
Crocodile|Snap
Turtle|Shell
Flamingo|Pink
Bat|Upside down
Wolf|Howl
Squirrel|Hoarding
Frog|Leap
Snail|Trail
Jellyfish|Sting
Hamster|Wheel
Unicorn|Mythical
Dragon|Fire
Dinosaur|Extinct
Beach|Sand
Airport|Waiting
Hospital|Emergency
Library|Quiet
Cinema|Dark
Gym|Sweat
Zoo|Cages
School|Bell
Supermarket|Trolley
Restaurant|Menu
Hotel|Key
Museum|Old
Casino|Risk
Prison|Bars
Farm|Early
Circus|Tent
Castle|Moat
Lighthouse|Warning
Theme park|Queue
Swimming pool|Splash
Nightclub|Loud
Hairdresser|Mirror
Dentist|Chair
Church|Ceremony
Bakery|Fresh
Petrol station|Pump
Launderette|Spin
Haunted house|Creaky
Treehouse|Ladder
Igloo|Blocks
Desert|Dry
Jungle|Vines
Volcano|Eruption
Island|Surrounded
Waterfall|Roar
Cave|Echo
Mountain|Peak
Space station|Floating
Moon|Phases
Pyramid|Ancient
Eiffel Tower|Landmark
Statue of Liberty|Torch
Great Wall of China|Long
Las Vegas|Neon
Venice|Water
Egypt|Tombs
Australia|Far away
Antarctica|Cold
Umbrella|Rain
Toothbrush|Twice a day
Mirror|Reflection
Pillow|Head
Alarm clock|Annoying
Candle|Flicker
Ladder|Climb
Scissors|Cut
Suitcase|Packing
Backpack|Straps
Sunglasses|Shade
Wallet|Pocket
Headphones|Ears
Television|Remote
Fridge|Hum
Microwave|Beep
Washing machine|Cycle
Vacuum cleaner|Suck
Toilet|Flush
Shower|Singing
Bathtub|Bubbles
Sofa|Comfy
Bunk bed|Top or bottom
Piano|Keys
Guitar|Strings
Drums|Beat
Violin|Bow
Trumpet|Blow
Microphone|Voice
Camera|Smile
Telescope|Stars
Compass|Direction
Map|Lost
Calculator|Numbers
Passport|Stamp
Light bulb|Idea
Balloon|Pop
Kite|Wind
Teddy bear|Cuddle
Yo-yo|Up and down
Jigsaw|Pieces
Trampoline|Bounce
Fireworks|Bang
Snowman|Carrot
Christmas tree|Decorated
Pumpkin|Carved
Diamond|Expensive
Crown|Royal
Sword|Duel
Treasure chest|Buried
Parachute|Fall
Tent|Outdoors
Hammer|Hit
Key|Turn
Bicycle|Balance
Motorbike|Helmet
Helicopter|Spinning
Submarine|Deep
Rocket|Countdown
Train|Tracks
Taxi|Fare
Ambulance|Siren
Tractor|Field
Hot air balloon|Basket
Skateboard|Tricks
Rollercoaster|Scream
Cruise ship|Buffet
Canoe|Paddle
Football|Kick
Basketball|Dribble
Tennis|Racket
Golf|Hole
Boxing|Gloves
Bowling|Strike
Surfing|Waves
Skiing|Slope
Ice skating|Slippery
Karate|Belt
Chess|Strategy
Darts|Aim
Marathon|Endurance
Yoga|Stretch
Fishing|Patience
Camping|Sleeping bag
Karaoke|Lyrics
Hide and seek|Count
Olympics|Medals
Doctor|Clipboard
Firefighter|Pole
Police officer|Badge
Astronaut|Suit
Pilot|Captain
Chef|Hat
Teacher|Marking
Magician|Trick
Clown|Nose
Farmer|Boots
Judge|Decision
Lifeguard|Whistle
Detective|Clues
Spy|Secret
Pirate|Ship
Ninja|Silent
Cowboy|Hat
Knight|Armour
King|Rule
Mermaid|Tail
Vampire|Bite
Zombie|Brains
Ghost|See-through
Witch|Potion
Wizard|Robe
Robot|Metal
Alien|Visitor
Superhero|Cape
Santa Claus|Beard
Tooth fairy|Coin
Easter Bunny|Hidden
Wedding|Ring
Birthday party|Yearly
Funeral|Flowers
Halloween|Costume
Christmas|Presents
Valentine's Day|Card
New Year's Eve|Midnight
Holiday|Relax
First date|Nervous
Job interview|Questions
Exam|Revision
Driving test|Pass or fail
Haircut|Trim
Tattoo|Permanent
Sunburn|Red
Hiccups|Sudden
Sneeze|Tissue
Nightmare|Wake
Rainbow|Colours
Thunderstorm|Flash
Tornado|Twist
Snow|Flakes
Earthquake|Shake
Shadow|Follows
Quicksand|Sinking
Time machine|Past
Selfie|Pose
Password|Forgotten
Wi-Fi|Invisible
Video game|Levels
""".trim().lines().map { line ->
    val (word, hint) = line.split("|")
    Secret(word, hint)
}
