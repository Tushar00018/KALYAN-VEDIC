package com.kalyanvedic.seeder.generator;

import java.util.List;

/**
 * Pure, stateless deterministic PRNG and domain-realistic Indian event & convention hall data pools.
 * Using SplitMix64 mixing guarantees identical output for a given (seed, salt, index) regardless
 * of thread count, batch size, or execution order.
 */
public final class DeterministicRandom {

    private DeterministicRandom() {}

    public static long mix64(long seed, long salt, long index) {
        long z = seed ^ (salt * 0x9E3779B97F4A7C15L) ^ (index * 0xBF58476D1CE4E5B9L);
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    public static int pickIndex(long seed, long salt, long index, int bound) {
        long h = mix64(seed, salt, index);
        return (int) (Long.remainderUnsigned(h, bound));
    }

    public static <T> T pick(long seed, long salt, long index, T[] items) {
        return items[pickIndex(seed, salt, index, items.length)];
    }

    public static <T> T pick(long seed, long salt, long index, List<T> items) {
        return items.get(pickIndex(seed, salt, index, items.size()));
    }

    public static int nextInt(long seed, long salt, long index, int minInclusive, int maxInclusive) {
        if (maxInclusive <= minInclusive) {
            return minInclusive;
        }
        return minInclusive + pickIndex(seed, salt, index, (maxInclusive - minInclusive) + 1);
    }

    public static double nextDouble01(long seed, long salt, long index) {
        long h = mix64(seed, salt, index) >>> 11;
        return h * 0x1.0p-53;
    }

    public record CityGeo(String city, String state, double lat, double lng, String[] localities) {}

    public static final CityGeo[] CITIES = {
            new CityGeo("Bengaluru", "Karnataka", 12.9716, 77.5946,
                    new String[]{"JP Nagar", "Malleshwaram", "Indiranagar", "Jayanagar", "Basavanagudi", "Whitefield", "Yelahanka", "Rajajinagar"}),
            new CityGeo("Mysuru", "Karnataka", 12.2958, 76.6394,
                    new String[]{"Vijayanagar", "Saraswathipuram", "Gokulam", "Kuvempunagar", "Hebbal"}),
            new CityGeo("Chennai", "Tamil Nadu", 13.0827, 80.2707,
                    new String[]{"T. Nagar", "Mylapore", "Adyar", "Anna Nagar", "Velachery", "OMR Thoraipakkam"}),
            new CityGeo("Hyderabad", "Telangana", 17.3850, 78.4867,
                    new String[]{"Banjara Hills", "Jubilee Hills", "Madhapur", "Gachibowli", "Secunderabad", "Kondapur"}),
            new CityGeo("Mumbai", "Maharashtra", 19.0760, 72.8777,
                    new String[]{"Andheri West", "Bandra", "Powai", "Juhu", "Thane West", "Dadar"}),
            new CityGeo("Pune", "Maharashtra", 18.5204, 73.8567,
                    new String[]{"Koregaon Park", "Kothrud", "Baner", "Viman Nagar", "Shivajinagar"}),
            new CityGeo("New Delhi", "Delhi", 28.6139, 77.2090,
                    new String[]{"Chhatarpur", "South Extension", "Punjabi Bagh", "Dwarka", "Vasant Kunj"}),
            new CityGeo("Jaipur", "Rajasthan", 26.9124, 75.7873,
                    new String[]{"Malviya Nagar", "Vaishali Nagar", "C-Scheme", "Mansarovar", "Amer Road"}),
            new CityGeo("Kochi", "Kerala", 9.9312, 76.2673,
                    new String[]{"Edappally", "Kakkanad", "Fort Kochi", "Vyttila", "Aluva"}),
            new CityGeo("Ahmedabad", "Gujarat", 23.0225, 72.5714,
                    new String[]{"SG Highway", "Satellite", "Navrangpura", "Prahlad Nagar", "Bopal"}),
            new CityGeo("Kolkata", "West Bengal", 22.5726, 88.3639,
                    new String[]{"Salt Lake", "New Town", "Ballygunge", "Park Street", "Alipore"}),
            new CityGeo("Coimbatore", "Tamil Nadu", 11.0168, 76.9558,
                    new String[]{"RS Puram", "Peelamedu", "Race Course", "Gandhipuram"}),
            new CityGeo("Mangaluru", "Karnataka", 12.9141, 74.8560,
                    new String[]{"Kadri", "Bejai", "Hampankatta", "Surathkal"}),
            new CityGeo("Madurai", "Tamil Nadu", 9.9252, 78.1198,
                    new String[]{"KK Nagar", "Anna Nagar", "Simmakkal", "Thiruparankundram"}),
            new CityGeo("Tirupati", "Andhra Pradesh", 13.6288, 79.4192,
                    new String[]{"Tiruchanoor Road", "Alipiri", "KT Road", "Renigunta Road"})
    };

    public static final String[] FIRST_NAMES = {
            "Aarav", "Aditi", "Aditya", "Aishwarya", "Akash", "Ananya", "Anirudh", "Anjali",
            "Arjun", "Arvind", "Bhavana", "Chaitanya", "Deepak", "Deepika", "Devika", "Divya",
            "Ganesh", "Gayathri", "Harish", "Harshita", "Ishaan", "Janani", "Karthik", "Kavya",
            "Kiran", "Krishna", "Lakshmi", "Madhavi", "Mahesh", "Manasa", "Meenakshi", "Mohan",
            "Nandini", "Narayan", "Neha", "Nikhil", "Padma", "Pooja", "Pradeep", "Pranav",
            "Prashanth", "Priya", "Raghavendra", "Rahul", "Rajesh", "Ramesh", "Rashmi", "Revathi",
            "Rohit", "Rukmini", "Sandeep", "Sanjay", "Santosh", "Saraswati", "Shalini", "Shankar",
            "Shilpa", "Shreya", "Siddharth", "Sneha", "Srinivas", "Subramanian", "Sudha", "Suresh",
            "Swathi", "Tanvi", "Varun", "Vasudha", "Venkatesh", "Vidya", "Vikram", "Vivek"
    };

    public static final String[] LAST_NAMES = {
            "Acharya", "Agarwal", "Aiyar", "Bhat", "Bhattacharya", "Chakraborty", "Choudhary",
            "Desai", "Deshpande", "Gowda", "Gupta", "Hegde", "Iyer", "Jain", "Joshi", "Kulkarni",
            "Kumar", "Menon", "Mishra", "Mukherjee", "Murthy", "Naidu", "Nair", "Patel", "Pillai",
            "Prabhu", "Rao", "Reddy", "Sastry", "Sen", "Sharma", "Shenoy", "Shetty", "Singh",
            "Subramanyam", "Sundaram", "Tiwari", "Varma", "Venkataraman", "Verma"
    };

    public static final String[] PROVIDER_PREFIXES = {
            "Sri", "Shree", "Vedic", "Royal", "Grand", "Sanskriti", "Kalash", "Mangalya",
            "Kalyana", "Aaradhya", "Surya", "Chandrika", "Ananda", "Utsav", "Sringeri", "Navaratna",
            "Padmavati", "Lakshmi", "Rajarajeshwari", "Divya", "Tulsi", "Shubha", "Vaishnavi", "Pavitra"
    };

    public static final String[] HALL_SUFFIXES = {
            "Kalyana Mandapam", "Vedic Convention Palace", "Heritage Bhavan", "Mahal & Courtyard",
            "Residency Banquet Hall", "Sabha Mandapam", "Darbar Convention Center", "Gardens & Pavilion"
    };

    public static final String[] CATERING_NAMES = {
            "Sattvic Banana Leaf Pure Veg Feast", "Royal Brahmin Traditional Bhojana",
            "South Indian Grand Muhurtham Catering", "North-South Royal Wedding Buffet",
            "Udupi Heritage Temple Style Catering", "Chettinad & Vedic Festive Platter"
    };

    public static final String[] DECOR_NAMES = {
            "Jasmine & Marigold Vedic Mandapam Decor", "Temple Pillar Floral & Brass Deepam Theme",
            "Lotus Pavilion & Toran Entrance Setup", "Royal Sandalwood & Orchid Reception Stage",
            "Eco-Friendly Banana Stem & Flower Arch"
    };

    public static final String[] MUSIC_NAMES = {
            "Auspicious Nadaswaram & Thavil Ensemble", "Carnatic Flute & Veena Classical Troupe",
            "Vedic Chanting & Mangala Vadya Group", "Fusion Acoustic & Sangeet DJ Package",
            "Traditional Shehnai & Tabla Recital"
    };

    public static final String[] PHOTO_NAMES = {
            "Candid Wedding & Vedic Ritual Cinema", "4K Drone + Traditional Muhurtham Coverage",
            "Heritage Album & Pre-Wedding Portrait Suite", "Live Ceremony Streaming & Highlight Reel"
    };

    public static final String[] HALL_FACILITIES = {
            "Central Air Conditioning", "Valet & Covered Parking", "Authentic Homa Kunda Pit",
            "Dedicated Pure Veg Dining Hall", "Bridal & Groom Luxury Green Rooms",
            "24x7 DG Power Backup", "Wheelchair Accessible Ramp & Lift", "Acoustic Sound System",
            "Priest Pooja Arrangement Stand", "High-Speed Wi-Fi & Live Stream Ready"
    };

    public static final String[] ADDON_FACILITIES = {
            "Certified Trained Staff", "Customizable Packages", "On-Site Coordinator Included",
            "Eco-Friendly Materials", "Hygienic Setup & Sanitization", "Punctual Muhurtham Delivery"
    };

    public static final String[] STREET_NAMES = {
            "Temple View Main Road", "100 Feet Ring Road", "Heritage Palace Avenue",
            "Cross Cut Road", "Bazaar Street", "Ashoka Pillar Road", "MG Road", "Gandhi Bazar Main Rd"
    };

    public static final String[] REVIEW_POSITIVE = {
            "Exceptional Vedic ambiance, spotless dining hall, and very cooperative management staff.",
            "Booked for our family naming ceremony. Traditional pillars and lighting made photos look timeless.",
            "Seamless hospitality from parking to muhurtham arrangements. Guests praised the acoustics and cooling.",
            "Authentic atmosphere, pure sattvic dining kitchen, and zero hidden charges. Highly recommended.",
            "Spacious mandapam with dedicated priest pooja setup and ample green rooms for the entire family."
    };

    public static final String[] REVIEW_NEUTRAL = {
            "Good venue and neat maintenance overall; weekend parking near the entrance got a little busy.",
            "Pleasant traditional hall and helpful staff, though sound check took an extra 20 minutes.",
            "Service quality matched expectations cleanly; minor coordination delay during evening turnover."
    };

    public static final String[] REVIEW_CRITICAL = {
            "Venue itself is spacious, but AC cooling in the upper balcony could have been stronger for afternoon peak.",
            "Had minor confusion on extra hour billing at checkout, later resolved by the manager."
    };

    public static final String[] CANCELLATION_REASONS = {
            "Family muhurtham date rescheduled by astrologer",
            "Guest count exceeded hall capacity, upgrading to larger venue",
            "Travel constraints for overseas relatives",
            "Event postponed due to unforeseen family commitment",
            "Switched to alternate date within the same month"
    };

    public static final String[] FAILURE_REASONS = {
            "Bank UPI gateway timeout during 3DS challenge",
            "Insufficient balance or daily debit limit exceeded",
            "Customer closed checkout window before authorization",
            "Issuing bank declined transaction due to risk check"
    };

    public static final String[] HALL_IMAGES = {
            "https://images.unsplash.com/photo-1519167758481-83f550bb49b3?auto=format&fit=crop&w=1200&q=80",
            "https://images.unsplash.com/photo-1545232979-fbf6c6328639?auto=format&fit=crop&w=1200&q=80",
            "https://images.unsplash.com/photo-1464366400600-7168b8af9bc3?auto=format&fit=crop&w=1200&q=80",
            "https://images.unsplash.com/photo-1511795409834-ef04bbd61622?auto=format&fit=crop&w=1200&q=80",
            "https://images.unsplash.com/photo-1520854221256-17451cc331bf?auto=format&fit=crop&w=1200&q=80",
            "https://images.unsplash.com/photo-1583939003579-730e3918a45a?auto=format&fit=crop&w=1200&q=80",
            "https://images.unsplash.com/photo-1519741497674-611481863552?auto=format&fit=crop&w=1200&q=80"
    };

    public static final String[] CATERING_IMAGES = {
            "https://images.unsplash.com/photo-1555244162-803834f70033?auto=format&fit=crop&w=1200&q=80",
            "https://images.unsplash.com/photo-1610057099443-fde8c4d50f91?auto=format&fit=crop&w=1200&q=80",
            "https://images.unsplash.com/photo-1504674900247-0877df9cc836?auto=format&fit=crop&w=1200&q=80"
    };

    public static final String[] DECOR_IMAGES = {
            "https://images.unsplash.com/photo-1527529482837-4698179dc6ce?auto=format&fit=crop&w=1200&q=80",
            "https://images.unsplash.com/photo-1519225421980-715cb0215aed?auto=format&fit=crop&w=1200&q=80"
    };

    public static final String[] MUSIC_IMAGES = {
            "https://images.unsplash.com/photo-1465847899084-d164df4dedc6?auto=format&fit=crop&w=1200&q=80",
            "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?auto=format&fit=crop&w=1200&q=80"
    };

    public static final String[] PHOTO_IMAGES = {
            "https://images.unsplash.com/photo-1516035069371-29a1b244cc32?auto=format&fit=crop&w=1200&q=80",
            "https://images.unsplash.com/photo-1537633552985-df8429e8048b?auto=format&fit=crop&w=1200&q=80"
    };

    public static final String[] AVATAR_IMAGES = {
            "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?auto=format&fit=crop&w=400&q=80",
            "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?auto=format&fit=crop&w=400&q=80",
            "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=400&q=80",
            "https://images.unsplash.com/photo-1494790108377-be9c29b29330?auto=format&fit=crop&w=400&q=80"
    };
}
