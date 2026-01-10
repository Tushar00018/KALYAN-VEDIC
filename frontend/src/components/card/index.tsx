import { useEffect, useState } from "react";
import Button from "@mui/material/Button";
import Card from "@mui/material/Card";
import CardActions from "@mui/material/CardActions";
import CardContent from "@mui/material/CardContent";
import Typography from "@mui/material/Typography";
import './card.scss';
import { Service } from "src/typing/responses";

interface ServiceCard {
    service: Service;
}

const ServiceCard: React.FC<ServiceCard> = ({ service }) => {
    const [index, setIndex] = useState(0);
    const [fade, setFade] = useState(true);
    const { serviceName, description, resource: { images } } = service;

    useEffect(() => {
        if (!images || images.length <= 1) return;

        const interval = setInterval(() => {
            setFade(false);
            setTimeout(() => {
                setIndex((prev) => (prev + 1) % images.length);
                setFade(true);
            }, 400);
        }, 5000);

        return () => clearInterval(interval);
    }, [images]);

    return (
        <Card className="service-card">
            <div className="fade-wrapper">
                <img
                    loading="lazy"
                    src={images?.[index]}
                    alt={serviceName}
                    className={`fade-image ${fade ? "fade-in" : "fade-out"}`}
                />
            </div>
            <CardContent>
                <Typography gutterBottom variant="h5">
                    {serviceName}
                </Typography>
                <Typography variant="body2" sx={{ color: "text.secondary" }}>
                    {description}
                </Typography>
            </CardContent>

            <CardActions>
                <Button size="small">Learn More</Button>
            </CardActions>
        </Card>
    );
};

export default ServiceCard;